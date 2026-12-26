package com.travel.module.workspace.service;

import com.travel.common.exception.BusinessException;
import com.travel.module.workspace.dto.Task;
import com.travel.module.workspace.dto.TaskRequest;
import com.travel.module.workspace.mapper.TaskMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskService {
    private final TaskMapper mapper;

    public List<Task> list(long owner, LocalDate day) {
        return mapper.list(owner, day);
    }

    public Task create(long owner, TaskRequest body) {
        Task task = build(UUID.randomUUID().toString(), body);
        mapper.insert(owner, task);
        return task;
    }

    public Task update(long owner, String id, TaskRequest body) {
        Task task = build(id, body);
        requireOwned(mapper.update(owner, task));
        return task;
    }

    public void delete(long owner, String id) {
        requireOwned(mapper.delete(owner, id));
    }

    private Task build(String id, TaskRequest body) {
        String title = body.title().strip();
        if (title.isEmpty()) throw new BusinessException(400, "请输入待办内容");
        return new Task(id, body.day(), title, body.done());
    }

    // 对其他账号的记录和不存在的记录返回相同结果。
    private void requireOwned(int affected) {
        if (affected == 0) throw new BusinessException(404, "待办不存在");
    }
}
