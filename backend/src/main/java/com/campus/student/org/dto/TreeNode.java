package com.campus.student.org.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 组织树节点。用于「学院 → 专业 → 班级」与「楼栋 → 房间」两种树。
 */
@Data
public class TreeNode {

    private Long id;
    private String label;
    private String type;
    /** 该节点自身人数（班级=学生数，宿舍=入住人数） */
    private Integer count;

    private List<TreeNode> children = new ArrayList<>();

    public TreeNode() {}

    public TreeNode(Long id, String label, String type) {
        this.id = id;
        this.label = label;
        this.type = type;
    }

    public TreeNode(Long id, String label, String type, Integer count) {
        this.id = id;
        this.label = label;
        this.type = type;
        this.count = count;
    }
}
