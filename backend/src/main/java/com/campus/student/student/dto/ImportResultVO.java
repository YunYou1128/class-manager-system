package com.campus.student.student.dto;

import lombok.Data;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

/**
 * 导入结果。
 *
 * 语义：只要有一条错误，**整批不入库**（返回 inserted=0），
 * 避免"导入一半"的中间态 —— 那样用户没法判断到底导了多少、该重导哪些。
 */
@Data
public class ImportResultVO {

    /** 文件中的有效数据行数 */
    private int total;

    /** 实际入库行数（有错误时恒为 0） */
    private int inserted;

    private List<Item> errors = new ArrayList<>();

    public void addError(Integer row, String message) {
        errors.add(new Item(row, message));
    }

    public boolean hasError() {
        return !errors.isEmpty();
    }

    @Getter
    public static class Item {
        /** Excel 行号，方便用户直接定位 */
        private final Integer row;
        private final String message;

        public Item(Integer row, String message) {
            this.row = row;
            this.message = message;
        }
    }
}
