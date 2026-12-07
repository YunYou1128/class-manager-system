package com.campus.student.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.student.common.IdCount;
import com.campus.student.org.domain.Clazz;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ClazzMapper extends BaseMapper<Clazz> {

    /** 批量统计各专业下的班级数 */
    @Select("""
            <script>
            SELECT major_id AS id, COUNT(*) AS cnt
            FROM clazz
            WHERE deleted_at = '1970-01-01 00:00:00.000'
              AND major_id IN
              <foreach collection="ids" item="mid" open="(" separator="," close=")">#{mid}</foreach>
            GROUP BY major_id
            </script>
            """)
    List<IdCount> countByMajorIds(@Param("ids") List<Long> ids);
}
