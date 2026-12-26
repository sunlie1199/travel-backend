package com.travel.module.journal.mapper;

import com.travel.module.journal.dto.Journal.*;
import org.apache.ibatis.annotations.*;
import java.time.LocalDate;
import java.util.List;

/** 全部读写以账号为边界，管理员不例外。列表、日历聚合都不读取图片字节。 */
public interface JournalMapper {
    record Row(String id, LocalDate day, String time, Category category, String title,
               String content, int revision) {}
    record PhotoRef(String entryId, String photoId) {}

    String FILTER = """
            FROM journal_entries WHERE owner_id=#{owner}
            <if test="filter.tripId != null">
                AND EXISTS (SELECT 1 FROM trip_journals tj JOIN trips t ON t.id=tj.trip_id
                    WHERE tj.entry_id=journal_entries.id AND tj.trip_id=#{filter.tripId} AND t.owner_id=#{owner})
            </if>
            <if test="filter.unlinked == true">
                AND NOT EXISTS (SELECT 1 FROM trip_journals tj WHERE tj.entry_id=journal_entries.id)
            </if>
            <if test="filter.month != null">
                AND entry_date BETWEEN #{filter.month} AND #{lastDay}
            </if>
            <if test="filter.day != null">AND entry_date=#{filter.day}</if>
            <if test="filter.category != null">AND category=#{filter.category}</if>
            <if test="filter.keyword != null and filter.keyword != ''">
                AND (LOCATE(LOWER(#{filter.keyword}),LOWER(title)) > 0
                  OR LOCATE(LOWER(#{filter.keyword}),LOWER(content)) > 0)
            </if>
            """;

    @Select("<script>SELECT COUNT(*) " + FILTER + "</script>")
    int count(@Param("owner") long owner, @Param("filter") Filter filter,
              @Param("lastDay") LocalDate lastDay);

    @Select("<script>SELECT id,entry_date,entry_time,category,title,content,revision " + FILTER
          + " ORDER BY entry_date DESC, entry_time DESC, created_at DESC, id DESC "
          + "LIMIT #{size} OFFSET #{offset}</script>")
    List<Row> list(@Param("owner") long owner, @Param("filter") Filter filter,
                   @Param("lastDay") LocalDate lastDay, @Param("size") int size, @Param("offset") int offset);

    @Select("""
            SELECT entry_date,category,COUNT(*) FROM journal_entries
            WHERE owner_id=#{owner} AND entry_date BETWEEN #{first} AND #{last}
            GROUP BY entry_date,category ORDER BY entry_date,category
            """)
    List<Marker> markers(@Param("owner") long owner, @Param("first") LocalDate first, @Param("last") LocalDate last);

    @Insert("""
            INSERT INTO journal_entries(id,owner_id,entry_date,entry_time,category,title,content)
            VALUES(#{id},#{owner},#{d.day},#{d.time},#{d.category},#{d.title},#{d.content})
            """)
    void insert(@Param("owner") long owner, @Param("id") String id, @Param("d") Draft draft);

    @Update("""
            UPDATE journal_entries SET entry_date=#{d.day},entry_time=#{d.time},category=#{d.category},
              title=#{d.title},content=#{d.content},revision=revision+1
            WHERE owner_id=#{owner} AND id=#{id} AND revision=#{d.revision}
            """)
    int update(@Param("owner") long owner, @Param("id") String id, @Param("d") Draft draft);

    @Delete("DELETE FROM journal_entries WHERE owner_id=#{owner} AND id=#{id} AND revision=#{revision}")
    int delete(@Param("owner") long owner, @Param("id") String id, @Param("revision") int revision);

    @Select("""
            SELECT t.id FROM trip_journals j JOIN trips t ON j.trip_id=t.id
            JOIN journal_entries e ON j.entry_id=e.id
            WHERE t.owner_id=#{owner} AND e.owner_id=#{owner} AND e.id=#{id}
              AND (e.category != 'TRAVEL' OR e.entry_date NOT BETWEEN t.start_date AND t.end_date)
            FOR UPDATE
            """)
    String invalidLink(@Param("owner") long owner, @Param("id") String id);

    @Select("SELECT COUNT(*) FROM journal_entries WHERE owner_id=#{owner} AND id=#{id}")
    int exists(@Param("owner") long owner, @Param("id") String id);

    @Select("""
            <script>
            SELECT p.entry_id,p.id FROM journal_photos p JOIN journal_entries e ON e.id=p.entry_id
            WHERE e.owner_id=#{owner} AND e.id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            ORDER BY p.entry_id,p.position_no
            </script>
            """)
    List<PhotoRef> photos(@Param("owner") long owner, @Param("ids") List<String> ids);

    @Insert("""
            INSERT INTO journal_photos(id,entry_id,position_no,mime_type,image_bytes,thumbnail)
            SELECT #{photo},id,#{position},#{file.original.type},#{file.original.bytes},#{file.thumbnail}
            FROM journal_entries WHERE owner_id=#{owner} AND id=#{entry}
            """)
    int attach(@Param("owner") long owner, @Param("entry") String entry, @Param("photo") String photo,
               @Param("position") int position, @Param("file") Attachment file);

    @Delete("""
            DELETE FROM journal_photos WHERE id=#{photo} AND entry_id=#{entry}
            AND EXISTS (SELECT 1 FROM journal_entries WHERE id=#{entry} AND owner_id=#{owner})
            """)
    int detach(@Param("owner") long owner, @Param("entry") String entry, @Param("photo") String photo);

    @Select("""
            <script>SELECT
            <choose><when test="small">'image/jpeg',p.thumbnail</when>
            <otherwise>p.mime_type,p.image_bytes</otherwise></choose>
            FROM journal_photos p JOIN journal_entries e ON e.id=p.entry_id
            WHERE e.owner_id=#{owner} AND p.id=#{photo}</script>
            """)
    Image image(@Param("owner") long owner, @Param("photo") String photo, @Param("small") boolean small);
}
