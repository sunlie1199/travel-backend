package com.travel.module.trip.service;

import com.travel.common.exception.BusinessException;
import com.travel.module.trip.dto.Trip.*;
import com.travel.module.trip.mapper.TripMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class TripService {
    private final TripMapper mapper;

    @Transactional(readOnly = true)
    public List<Summary> list(long owner) { return mapper.list(owner); }

    @Transactional(readOnly = true)
    public Detail detail(long owner, String id) {
        Summary trip = mapper.find(owner, id);
        if (trip == null) throw missing();
        return new Detail(trip, mapper.stops(id), mapper.expenses(id), mapper.photos(owner, id));
    }

    public String create(long owner, Form form) {
        validate(form);
        String id = UUID.randomUUID().toString();
        mapper.insert(owner, id, form);
        return id;
    }

    public void update(long owner, String id, int revision, Form form) {
        validate(form);
        begin(owner, id, revision);
        if (mapper.outside(id, form) > 0) {
            throw new BusinessException(400, "日期范围外还有行程、账单或游记，请先调整这些记录");
        }
        mapper.update(owner, id, form);
    }

    public void delete(long owner, String id, int revision) {
        begin(owner, id, revision);
        mapper.delete(owner, id);
    }

    /** 数组顺序即当日路线顺序。清空和重建仅影响选定日期，失败会回滚。 */
    public void plan(long owner, String id, int revision, LocalDate day, DayPlan plan) {
        Summary trip = begin(owner, id, revision);
        checkDay(trip, day);
        mapper.clearDay(id, day);
        if (!plan.stops().isEmpty()) mapper.addDay(id, day, plan.stops());
    }

    public void charge(long owner, String id, int revision, String expense, Charge charge) {
        Summary trip = begin(owner, id, revision);
        checkDay(trip, charge.day());
        if (expense == null) mapper.addExpense(id, UUID.randomUUID().toString(), charge);
        else if (mapper.editExpense(id, expense, charge) == 0) throw missing();
    }

    public void deleteExpense(long owner, String id, int revision, String expense) {
        begin(owner, id, revision);
        if (mapper.deleteExpense(id, expense) != 1) throw missing();
    }

    public void link(long owner, String id, String entry) {
        lock(owner, id);
        LocalDate day = mapper.lockJournal(owner, entry);
        if (day == null) throw missing();
        checkDay(mapper.find(owner, id), day);
        try {
            mapper.link(id, entry);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(409, "这篇游记已关联旅行，请先解除原关联");
        }
    }

    public void unlink(long owner, String id, String entry) {
        lock(owner, id);
        if (mapper.unlink(id, entry) != 1) throw missing();
    }

    // 对同一趟旅行串行写入，版本校验阻止旧窗口覆盖新计划或账单。
    private Summary begin(long owner, String id, int revision) {
        if (lock(owner, id) != revision) throw new BusinessException(409, "旅行已更新，请刷新后重试");
        mapper.bump(owner, id);
        return mapper.find(owner, id);
    }

    private int lock(long owner, String id) {
        Integer current = mapper.lock(owner, id);
        if (current == null) throw missing();
        return current;
    }

    private void validate(Form form) {
        long days = ChronoUnit.DAYS.between(form.start(), form.end()) + 1;
        if (days < 1 || days > 366 || form.start().getYear() < 1000 || form.end().getYear() > 9999) {
            throw new BusinessException(400, "请检查起止日期，单次旅行支持 1 至 366 天");
        }
    }

    private void checkDay(Summary trip, LocalDate day) {
        if (day.isBefore(trip.start()) || day.isAfter(trip.end())) {
            throw new BusinessException(400, "请选择旅行日期范围内的一天");
        }
    }

    private BusinessException missing() { return new BusinessException(404, "旅行或关联记录不存在"); }
}
