package org.javaboy.tienchin.clue.mapper;

import org.javaboy.tienchin.clue.domain.Clue;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.javaboy.tienchin.clue.domain.vo.ClueDetails;
import org.javaboy.tienchin.clue.domain.vo.ClueSummary;
import org.javaboy.tienchin.clue.domain.vo.ClueVO;
import org.javaboy.tienchin.common.core.domain.model.EchartsPoint;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author javaboy
 * @since 2022-12-14
 */
public interface ClueMapper extends BaseMapper<Clue> {

    List<ClueSummary> selectClueList(ClueVO clueVO);

    ClueDetails getClueDetailsByClueId(Integer clueId);

    List<EchartsPoint> increaseClue(ClueVO clueVO);

    List<EchartsPoint> totalClue(ClueVO clueVO);

    /**
     * 查询公海中的线索
     */
    List<ClueSummary> selectCluePoolList(ClueVO clueVO);

    /**
     * 领取公海线索，只有当前仍处于公海（status=3）时才能领取成功，返回影响行数用于判断并发抢占
     */
    int claimClue(@Param("clueId") Integer clueId, @Param("updateBy") String updateBy, @Param("nextTime") LocalDateTime nextTime);

    /**
     * 转派管理列表：已分配、跟进中、已回收的线索
     */
    List<ClueSummary> selectClueTransferList(ClueVO clueVO);

    /**
     * 可转派的坐席列表（取启用状态的系统用户）
     */
    List<Map<String, Object>> selectAssigneeList();

    /**
     * 转派线索：带 transfer 条件更新，返回影响行数用于判断是否已被他人先派走
     */
    int transferClue(@Param("clueId") Integer clueId, @Param("updateBy") String updateBy, @Param("nextTime") LocalDateTime nextTime);
}
