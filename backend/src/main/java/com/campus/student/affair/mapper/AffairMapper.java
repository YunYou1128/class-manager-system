package com.campus.student.affair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.campus.student.affair.domain.Affair;
import com.campus.student.affair.dto.AffairQuery;
import com.campus.student.affair.dto.AffairVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 事务数据访问层。
 * 列表与详情走 XML（要 join 出发布人姓名、班级名称）；
 * 单表增改走 MP BaseMapper。
 */
@Mapper
public interface AffairMapper extends BaseMapper<Affair> {

    IPage<AffairVO> selectVoPage(IPage<AffairVO> page, @Param("q") AffairQuery q);

    AffairVO selectVoById(@Param("id") Long id);

    /** 软删除：只改 deleted_at，不物理删除 */
    int softDelete(@Param("id") Long id);
}
