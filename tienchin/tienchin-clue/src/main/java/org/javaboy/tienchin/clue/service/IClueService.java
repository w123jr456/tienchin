package org.javaboy.tienchin.clue.service;

import org.javaboy.tienchin.clue.domain.Clue;
import com.baomidou.mybatisplus.extension.service.IService;
import org.javaboy.tienchin.clue.domain.vo.ClueDetails;
import org.javaboy.tienchin.clue.domain.vo.ClueSummary;
import org.javaboy.tienchin.clue.domain.vo.ClueVO;
import org.javaboy.tienchin.common.core.domain.AjaxResult;

import java.util.List;
import java.util.Map;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author javaboy
 * @since 2022-12-14
 */
public interface IClueService extends IService<Clue> {

    AjaxResult addClue(Clue clue);

    List<ClueSummary> selectClueList(ClueVO clueVO);

    AjaxResult getClueDetailsByClueId(Integer clueId);

    AjaxResult clueFollow(ClueDetails clueDetails);

    AjaxResult invalidClueFollow(ClueDetails clueDetails);

    AjaxResult getClueSummaryByClueId(Integer clueId);

    AjaxResult updateClue(Clue clue);

    AjaxResult deleteClueById(Integer[] clueId);

    AjaxResult clue2Business(Integer clueId);

    AjaxResult clueAnalysisData(ClueVO clueVO);

    /**
     * 回收超期未跟进的线索到公海
     *
     * @param protectDays 保护期（天），超过该天数未跟进即回收
     * @return 本次回收的线索条数
     */
    int recycleExpiredClues(Integer protectDays);

    /**
     * 公海线索列表
     */
    List<ClueSummary> selectCluePoolList(ClueVO clueVO);

    /**
     * 领取公海线索
     */
    AjaxResult claimClue(Integer clueId);

    /**
     * 转派管理列表
     */
    List<ClueSummary> selectClueTransferList(ClueVO clueVO);

    /**
     * 可转派的坐席列表
     */
    List<Map<String, Object>> selectAssigneeList();

    /**
     * 把线索转派给指定坐席
     *
     * @param clueId   线索编号
     * @param userId   目标坐席的用户ID
     * @param userName 目标坐席的登录名
     * @param deptId   目标坐席的部门ID
     */
    AjaxResult transferClue(Integer clueId, Long userId, String userName, Long deptId);
}
