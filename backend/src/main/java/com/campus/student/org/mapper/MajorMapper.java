package com.campus.student.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.student.common.IdCount;
import com.campus.student.org.domain.Major;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface MajorMapper extends BaseMapper<Major> {

    /** 批量统计各学院下的专业数（避免 N+1） */
    @Select("""
            <script>
            SELECT college_id AS id, COUNT(*) AS cnt
            FROM major
            WHERE deleted_at = '1970-01-01 00:00:00.000'
              AND college_id IN
              <foreach collection="ids" item="cid" open="(" separator="," close=")">#{cid}</foreach>
            GROUP BY college_id
            </script>
            """)
    List<IdCount> countByCollegeIds(@Param("ids") List<Long> ids);
}
