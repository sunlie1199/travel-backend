package com.travel.module.journal.service;

import com.travel.common.exception.BusinessException;
import com.travel.module.journal.dto.Journal.*;
import com.travel.module.journal.mapper.JournalMapper;
import com.travel.module.journal.mapper.JournalMapper.PhotoRef;
import com.travel.module.journal.mapper.JournalMapper.Row;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class JournalService {
    private static final int PAGE_SIZE = 12;
    private final JournalMapper mapper;
    private final JournalImages images;

    public List<Marker> calendar(long owner, LocalDate month) {
        return mapper.markers(owner, month.withDayOfMonth(1), month.withDayOfMonth(month.lengthOfMonth()));
    }

    @Transactional(readOnly = true)
    public Page search(long owner, Filter request) {
        LocalDate first = request.month() == null ? null : request.month().withDayOfMonth(1);
        LocalDate last = first == null ? null : first.withDayOfMonth(first.lengthOfMonth());
        Filter filter = new Filter(first, request.day(), request.category(),
                request.keyword() == null ? "" : request.keyword().strip(), request.page());
        int total = mapper.count(owner, filter, last);
        List<Row> rows = mapper.list(owner, filter, last, PAGE_SIZE, PAGE_SIZE * filter.page());
        if (rows.isEmpty()) return new Page(List.of(), total);

        // 一次批量查询本页图片标识，正文检索不加载二进制内容。
        var photos = mapper.photos(owner, rows.stream().map(Row::id).toList()).stream()
                .collect(Collectors.groupingBy(PhotoRef::entryId, Collectors.mapping(PhotoRef::photoId, Collectors.toList())));
        return new Page(rows.stream().map(row -> new Entry(row.id(), row.day(), row.time(), row.category(),
                row.title(), row.content(), row.revision(), photos.getOrDefault(row.id(), List.of()))).toList(), total);
    }

    /** 新照片、移除的照片和文本在同一事务提交，取消编辑不会产生临时文件。 */
    @Transactional
    public String save(long owner, String id, Draft d, List<MultipartFile> files) {
        if (d.day().getYear() < 1000 || d.day().getYear() > 9999) throw new BusinessException(400, "日期超出范围");
        if (d.photos().size() + files.size() > 4 || files.stream().mapToLong(MultipartFile::getSize).sum() > 8L * 1024 * 1024) {
            throw new BusinessException(400, "每条记录最多 4 张照片，每次新增照片合计不超过 8 MB");
        }
        if (d.content().isBlank() && d.title().isBlank() && files.isEmpty() && d.photos().isEmpty()) {
            throw new BusinessException(400, "写点文字或添加照片再保存");
        }
        List<Attachment> prepared = files.stream().map(images::prepare).toList();
        int position = 0;
        if (id == null) {
            if (d.revision() != 0 || !d.photos().isEmpty()) throw new BusinessException(400, "新增记录不能复用其他照片");
            id = UUID.randomUUID().toString();
            mapper.insert(owner, id, d);
        } else {
            requireCurrent(owner, id, mapper.update(owner, id, d));
            List<String> old = mapper.photos(owner, List.of(id)).stream().map(PhotoRef::photoId).toList();
            // 只允许保留原记录已有的图片，禁止跨记录引用，保留原来的相对顺序。
            if (!old.stream().filter(d.photos()::contains).toList().equals(d.photos())) {
                throw new BusinessException(400, "照片已变化，请刷新后重试");
            }
            for (String photo : old) {
                if (!d.photos().contains(photo)) mapper.detach(owner, id, photo);
            }
            position = d.revision() * 4;
        }
        for (var attachment : prepared) {
            int inserted = mapper.attach(owner, id, UUID.randomUUID().toString(), position++, attachment);
            if (inserted != 1) throw new BusinessException(409, "照片保存失败，请重试");
        }
        return id;
    }

    @Transactional
    public void delete(long owner, String id, int revision) {
        requireCurrent(owner, id, mapper.delete(owner, id, revision));
    }

    // 乐观锁防止两个窗口相互覆盖；别人的记录与不存在的记录均返回 404。
    private void requireCurrent(long owner, String id, int changed) {
        if (changed == 1) return;
        if (mapper.exists(owner, id) == 0) throw new BusinessException(404, "记录不存在");
        throw new BusinessException(409, "记录已在其他窗口更改，请先复制未保存内容，再刷新页面");
    }

    public Image image(long owner, String photo, boolean small) {
        return mapper.image(owner, photo, small);
    }
}
