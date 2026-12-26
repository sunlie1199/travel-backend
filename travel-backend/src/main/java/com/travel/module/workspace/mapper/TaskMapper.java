package com.travel.module.workspace.mapper;

import com.travel.module.workspace.dto.Task;
import org.apache.ibatis.annotations.*;
import java.time.LocalDate;
import java.util.List;

/** 所有查询和写入均带 owner_id，避免先查询再校验导致跨账号操作。 */
public interface TaskMapper {
    @Select("SELECT id, task_date, title, done FROM workspace_tasks "
          + "WHERE owner_id=#{owner} AND task_date=#{day} ORDER BY created_at, id")
    List<Task> list(@Param("owner") long owner, @Param("day") LocalDate day);

    @Insert("INSERT INTO workspace_tasks (id, owner_id, task_date, title, done) "
          + "VALUES (#{task.id}, #{owner}, #{task.day}, #{task.title}, #{task.done})")
    void insert(@Param("owner") long owner, @Param("task") Task task);

    @Update("UPDATE workspace_tasks SET task_date=#{task.day}, title=#{task.title}, done=#{task.done} "
          + "WHERE id=#{task.id} AND owner_id=#{owner}")
    int update(@Param("owner") long owner, @Param("task") Task task);

    @Delete("DELETE FROM workspace_tasks WHERE id=#{id} AND owner_id=#{owner}")
    int delete(@Param("owner") long owner, @Param("id") String id);
}
