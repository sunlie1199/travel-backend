package com.travel.module.trip.mapper;

import com.travel.module.trip.dto.Trip.*;
import org.apache.ibatis.annotations.*;

import java.time.LocalDate;
import java.util.List;

/** 主记录按登录账号查找。子表写入仅在同一事务锁定所属旅行后执行。 */
public interface TripMapper {
    String SUMMARY = """
            SELECT t.id, t.title, t.origin, t.destination, t.start_date, t.end_date,
                   t.companions, t.preferences, t.budget, t.status, t.revision,
                   COALESCE((SELECT SUM(amount) FROM trip_expenses WHERE trip_id=t.id),0) AS spent,
                   (SELECT COUNT(*) FROM trip_stops WHERE trip_id=t.id AND status='VISITED') AS visited,
                   (SELECT COUNT(*) FROM trip_stops WHERE trip_id=t.id) AS stops
            FROM trips t WHERE t.owner_id=#{owner}
            """;

    @Select(SUMMARY + " ORDER BY t.start_date DESC, t.id")
    List<Summary> list(@Param("owner") long owner);

    @Select(SUMMARY + " AND t.id=#{id}")
    Summary find(@Param("owner") long owner, @Param("id") String id);

    @Select("SELECT revision FROM trips WHERE owner_id=#{owner} AND id=#{id} FOR UPDATE")
    Integer lock(@Param("owner") long owner, @Param("id") String id);

    @Insert("""
            INSERT INTO trips(id,owner_id,title,origin,destination,start_date,end_date,companions,preferences,budget,status)
            VALUES(#{id},#{owner},#{f.title},#{f.origin},#{f.destination},#{f.start},#{f.end},
                   #{f.companions},#{f.preferences},#{f.budget},#{f.status})
            """)
    void insert(@Param("owner") long owner, @Param("id") String id, @Param("f") Form form);

    @Update("""
            UPDATE trips SET title=#{f.title},origin=#{f.origin},destination=#{f.destination},
                start_date=#{f.start},end_date=#{f.end},companions=#{f.companions},
                preferences=#{f.preferences},budget=#{f.budget},status=#{f.status}
            WHERE owner_id=#{owner} AND id=#{id}
            """)
    void update(@Param("owner") long owner, @Param("id") String id, @Param("f") Form form);

    @Update("UPDATE trips SET revision=revision+1 WHERE owner_id=#{owner} AND id=#{id}")
    void bump(@Param("owner") long owner, @Param("id") String id);

    @Delete("DELETE FROM trips WHERE owner_id=#{owner} AND id=#{id}")
    void delete(@Param("owner") long owner, @Param("id") String id);

    @Select("""
            SELECT COUNT(*) FROM (
                SELECT stop_date AS dt FROM trip_stops WHERE trip_id=#{id}
                UNION ALL SELECT spent_on FROM trip_expenses WHERE trip_id=#{id}
                UNION ALL SELECT e.entry_date FROM trip_journals j JOIN journal_entries e ON j.entry_id=e.id
                          WHERE j.trip_id=#{id}
            ) dates WHERE dt NOT BETWEEN #{f.start} AND #{f.end}
            """)
    int outside(@Param("id") String id, @Param("f") Form form);

    @Select("""
            SELECT stop_date,start_time,place,destination_id,notes,status FROM trip_stops
            WHERE trip_id=#{id} ORDER BY stop_date,position_no
            """)
    List<Visit> stops(@Param("id") String id);

    @Delete("DELETE FROM trip_stops WHERE trip_id=#{id} AND stop_date=#{day}")
    void clearDay(@Param("id") String id, @Param("day") LocalDate day);

    @Insert("""
            <script>
            INSERT INTO trip_stops(trip_id,stop_date,position_no,start_time,place,destination_id,notes,status) VALUES
            <foreach collection="items" item="s" index="i" separator=",">
            (#{id},#{day},#{i},#{s.time},#{s.place},#{s.destinationId},#{s.notes},#{s.status})
            </foreach>
            </script>
            """)
    void addDay(@Param("id") String id, @Param("day") LocalDate day, @Param("items") List<Stop> stops);

    @Select("SELECT id,spent_on,category,description,amount FROM trip_expenses WHERE trip_id=#{id} ORDER BY spent_on DESC,id")
    List<Expense> expenses(@Param("id") String id);

    @Insert("""
            INSERT INTO trip_expenses(id,trip_id,spent_on,category,description,amount)
            VALUES(#{expense},#{id},#{c.day},#{c.category},#{c.description},#{c.amount})
            """)
    void addExpense(@Param("id") String id, @Param("expense") String expense, @Param("c") Charge charge);

    @Update("""
            UPDATE trip_expenses SET spent_on=#{c.day},category=#{c.category},
                description=#{c.description},amount=#{c.amount} WHERE trip_id=#{id} AND id=#{expense}
            """)
    int editExpense(@Param("id") String id, @Param("expense") String expense, @Param("c") Charge charge);

    @Delete("DELETE FROM trip_expenses WHERE trip_id=#{id} AND id=#{expense}")
    int deleteExpense(@Param("id") String id, @Param("expense") String expense);

    @Select("""
            SELECT p.id,e.entry_date FROM trip_journals j JOIN journal_entries e ON j.entry_id=e.id
            JOIN journal_photos p ON p.entry_id=e.id WHERE j.trip_id=#{id} AND e.owner_id=#{owner}
            ORDER BY e.entry_date DESC,e.entry_time DESC,e.id,p.position_no
            """)
    List<Photo> photos(@Param("owner") long owner, @Param("id") String id);

    @Select("SELECT entry_date FROM journal_entries WHERE owner_id=#{owner} AND id=#{entry} AND category='TRAVEL' FOR UPDATE")
    LocalDate lockJournal(@Param("owner") long owner, @Param("entry") String entry);

    @Insert("INSERT INTO trip_journals(entry_id,trip_id) VALUES (#{entry},#{id})")
    void link(@Param("id") String id, @Param("entry") String entry);

    @Delete("DELETE FROM trip_journals WHERE trip_id=#{id} AND entry_id=#{entry}")
    int unlink(@Param("id") String id, @Param("entry") String entry);
}
