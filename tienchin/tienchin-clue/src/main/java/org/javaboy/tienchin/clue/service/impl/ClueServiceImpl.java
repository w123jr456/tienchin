package org.javaboy.tienchin.clue.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.javaboy.tienchin.assignment.service.IAssignmentService;
import org.javaboy.tienchin.business.domain.Business;
import org.javaboy.tienchin.business.service.IBusinessService;
import org.javaboy.tienchin.assignment.domain.Assignment;
import org.javaboy.tienchin.clue.domain.Clue;
import org.javaboy.tienchin.clue.domain.vo.ClueDetails;
import org.javaboy.tienchin.clue.domain.vo.ClueSummary;
import org.javaboy.tienchin.clue.domain.vo.ClueVO;
import org.javaboy.tienchin.clue.mapper.ClueMapper;
import org.javaboy.tienchin.clue.service.IClueService;
import org.javaboy.tienchin.common.constant.TienChinConstants;
import org.javaboy.tienchin.common.core.domain.AjaxResult;
import org.javaboy.tienchin.common.core.domain.model.EchartsPoint;
import org.javaboy.tienchin.common.core.domain.model.LineChartData;
import org.javaboy.tienchin.common.utils.SecurityUtils;
import org.javaboy.tienchin.follow.domain.FollowRecord;
import org.javaboy.tienchin.follow.service.IFollowRecordService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author javaboy
 * @since 2022-12-14
 */
@Service
public class ClueServiceImpl extends ServiceImpl<ClueMapper, Clue> implements IClueService {

    /**
     * 未配置保护期时使用的默认天数
     */
    private static final int DEFAULT_PROTECT_DAYS = 7;

    @Autowired
    IAssignmentService assignmentService;

    @Autowired
    IFollowRecordService followRecordService;

    @Autowired
    ClueMapper clueMapper;

    @Autowired
    IBusinessService businessService;

    @Override
    @Transactional
    public AjaxResult addClue(Clue clue) {
        QueryWrapper<Clue> qw = new QueryWrapper<>();
        qw.lambda().eq(Clue::getPhone, clue.getPhone());
        Clue one = getOne(qw);
        if (one != null) {
            return AjaxResult.error("手机号码重复，线索录入失败");
        }
        clue.setNextTime(LocalDateTime.now().plusHours(TienChinConstants.NEXT_FOLLOW_TIME));
        clue.setCreateBy(SecurityUtils.getUsername());
        clue.setCreateTime(LocalDateTime.now());
        //添加线索
        save(clue);
        //添加线索默认的分配人
        Assignment assignment = new Assignment();
        assignment.setAssignId(clue.getClueId());
        assignment.setLatest(true);
        assignment.setType(TienChinConstants.CLUE_TYPE);
        assignment.setUserName(SecurityUtils.getUsername());
        assignment.setUserId(SecurityUtils.getUserId());
        assignment.setDeptId(SecurityUtils.getDeptId());
        assignment.setCreateBy(SecurityUtils.getUsername());
        assignment.setCreateTime(LocalDateTime.now());
        assignmentService.save(assignment);
        return AjaxResult.success("线索录入成功");
    }

    @Override
    public List<ClueSummary> selectClueList(ClueVO clueVO) {
        return clueMapper.selectClueList(clueVO);
    }

    @Override
    public AjaxResult getClueDetailsByClueId(Integer clueId) {
        ClueDetails cd = clueMapper.getClueDetailsByClueId(clueId);
        return AjaxResult.success(cd);
    }

    @Override
    @Transactional
    public AjaxResult clueFollow(ClueDetails clueDetails) {
        //1. 更新 tienchin_clue 表
        Clue clue = new Clue();
        //先将 clueDetails 中的属性拷贝到 clue 中
        BeanUtils.copyProperties(clueDetails, clue);
        clue.setStatus(TienChinConstants.CLUE_FOLLOWING);
        updateById(clue);
        //2。 更新 tienchin_clue_follow 表
        FollowRecord record = new FollowRecord();
        record.setAssignId(clueDetails.getClueId());
        record.setCreateBy(SecurityUtils.getUsername());
        record.setCreateTime(LocalDateTime.now());
        record.setType(TienChinConstants.CLUE_TYPE);
        record.setInfo(clueDetails.getRecord());
        followRecordService.save(record);
        return AjaxResult.success("线索跟进成功");
    }

    @Override
    @Transactional
    public AjaxResult invalidClueFollow(ClueDetails clueDetails) {
        //如果已经失败了三次了，则这条线索直接变为伪线索
        Clue c = getById(clueDetails.getClueId());
        if (c.getFailCount() == 3) {
            //无效线索次数已达极限
            UpdateWrapper<Clue> updateWrapper = new UpdateWrapper<>();
            updateWrapper.lambda().set(Clue::getStatus, TienChinConstants.CLUE_INVALIDATE).eq(Clue::getClueId, clueDetails.getClueId());
            update(updateWrapper);
            return AjaxResult.success("无效线索设置成功");
        }
        //1. 首先需要设置线索表中的 fail_count 字段+1
        UpdateWrapper<Clue> uw = new UpdateWrapper<>();
        uw.lambda().setSql("fail_count=fail_count+1").eq(Clue::getClueId, clueDetails.getClueId());
        update(uw);
        //2。需要往线索记录表中添加一条记录
        FollowRecord record = new FollowRecord();
        record.setInfo(clueDetails.getRecord());
        record.setType(TienChinConstants.CLUE_TYPE);
        record.setCreateTime(LocalDateTime.now());
        record.setCreateBy(SecurityUtils.getUsername());
        record.setAssignId(clueDetails.getClueId());
        followRecordService.save(record);
        return AjaxResult.success("无效线索设置成功");
    }

    @Override
    public AjaxResult getClueSummaryByClueId(Integer clueId) {
        Clue c = getById(clueId);
        return AjaxResult.success(c);
    }

    @Override
    public AjaxResult updateClue(Clue clue) {
        return updateById(clue) ? AjaxResult.success("更新成功") : AjaxResult.error("更新失败");
    }

    @Override
    public AjaxResult deleteClueById(Integer[] clueIds) {
        UpdateWrapper<Clue> uw = new UpdateWrapper<>();
        uw.lambda().set(Clue::getDelFlag, 1).in(Clue::getClueId, clueIds);
        return update(uw) ? AjaxResult.success("更新成功") : AjaxResult.error("更新失败");
    }

    @Override
    @Transactional
    public AjaxResult clue2Business(Integer clueId) {
        Clue clue = getById(clueId);
        Business business = new Business();
        BeanUtils.copyProperties(clue, business);
        business.setCreateBy(SecurityUtils.getUsername());
        business.setCreateTime(LocalDateTime.now());
        business.setEndTime(null);
        business.setFailCount(0);
        business.setNextTime(null);
        business.setRemark(null);
        business.setUpdateBy(null);
        business.setUpdateTime(null);
        business.setNextTime(LocalDateTime.now().plusHours(TienChinConstants.NEXT_FOLLOW_TIME));
        business.setStatus(TienChinConstants.BUSINESS_ALLOCATED);
        //1. 删除线索
        UpdateWrapper<Clue> uw = new UpdateWrapper<>();
        uw.lambda().set(Clue::getDelFlag, 1).eq(Clue::getClueId, clueId);
        update(uw);
        //2。添加商机
        businessService.save(business);
        //3. 默认情况下，将商机分配给 admin，将来由 admin再将商机分配给不同的客户专员
        Assignment assignment = new Assignment();
        assignment.setUserName(TienChinConstants.AMDIN_USERNAME);
        assignment.setType(TienChinConstants.BUSINESS_TYPE);
        assignment.setCreateBy(SecurityUtils.getUsername());
        assignment.setCreateTime(LocalDateTime.now());
        assignment.setAssignId(business.getBusinessId());
        assignment.setDeptId(TienChinConstants.ADMIN_DEPT_ID);
        assignment.setUserId(TienChinConstants.ADMIN_ID);
        assignment.setLatest(true);
        assignmentService.save(assignment);
        return AjaxResult.success("线索成功转为商机");
    }

    @Override
    public AjaxResult clueAnalysisData(ClueVO clueVO) {
        if (clueVO.getParams().get("beginTime")==null||clueVO.getParams().get("endTime")==null) {
            clueVO.getParams().put("beginTime", LocalDateTime.now().minusWeeks(1));
            clueVO.getParams().put("endTime", LocalDateTime.now().plusWeeks(1));
        }
        List<EchartsPoint> increaseClue = clueMapper.increaseClue(clueVO);
        List<EchartsPoint> totalClue = clueMapper.totalClue(clueVO);
        LineChartData lineChartData = new LineChartData();
        lineChartData.setIncrease(increaseClue);
        lineChartData.setTotal(totalClue);
        return AjaxResult.success(lineChartData);
    }

    @Override
    @Transactional
    public int recycleExpiredClues(Integer protectDays) {
        int days = (protectDays == null || protectDays <= 0) ? DEFAULT_PROTECT_DAYS : protectDays;
        LocalDateTime deadline = LocalDateTime.now().minusDays(days);
        // 1. 找出状态为“已分配/跟进中”、但下次跟进时间已经超过保护期的线索
        QueryWrapper<Clue> expiredQuery = new QueryWrapper<>();
        expiredQuery.lambda()
                .in(Clue::getStatus, TienChinConstants.CLUE_ALLOCATED, TienChinConstants.CLUE_FOLLOWING)
                .lt(Clue::getNextTime, deadline)
                .eq(Clue::getDelFlag, 0);
        List<Clue> expiredList = list(expiredQuery);
        if (expiredList.isEmpty()) {
            return 0;
        }
        List<Integer> clueIds = expiredList.stream().map(Clue::getClueId).collect(Collectors.toList());
        // 2. 线索状态置为“回收”，同时标记需要重新转派
        UpdateWrapper<Clue> clueUpdate = new UpdateWrapper<>();
        clueUpdate.lambda()
                .set(Clue::getStatus, TienChinConstants.CLUE_RECOVERY)
                .set(Clue::getTransfer, true)
                .set(Clue::getUpdateTime, LocalDateTime.now())
                .in(Clue::getClueId, clueIds);
        update(clueUpdate);
        // 3. 释放归属关系：把当前分配记录置为历史记录，线索因此回到公海
        UpdateWrapper<Assignment> assignmentUpdate = new UpdateWrapper<>();
        assignmentUpdate.lambda()
                .set(Assignment::getLatest, false)
                .eq(Assignment::getType, TienChinConstants.CLUE_TYPE)
                .eq(Assignment::getLatest, true)
                .in(Assignment::getAssignId, clueIds);
        assignmentService.update(assignmentUpdate);
        return clueIds.size();
    }

    @Override
    public List<ClueSummary> selectCluePoolList(ClueVO clueVO) {
        return clueMapper.selectCluePoolList(clueVO);
    }

    @Override
    @Transactional
    public AjaxResult claimClue(Integer clueId) {
        Clue clue = getById(clueId);
        if (clue == null || Integer.valueOf(1).equals(clue.getDelFlag())) {
            return AjaxResult.error("线索不存在或已删除");
        }
        if (!Integer.valueOf(TienChinConstants.CLUE_RECOVERY).equals(clue.getStatus())) {
            return AjaxResult.error("该线索不在公海中，无法领取");
        }
        // 1. 带 status=3 条件更新，影响行数为 0 说明已被别人抢先领取
        LocalDateTime nextTime = LocalDateTime.now().plusHours(TienChinConstants.NEXT_FOLLOW_TIME);
        int rows = clueMapper.claimClue(clueId, SecurityUtils.getUsername(), nextTime);
        if (rows == 0) {
            return AjaxResult.error("手慢了，该线索刚刚已被他人领取");
        }
        // 2. 生成一条新的分配记录，归属人为当前登录用户
        Assignment assignment = new Assignment();
        assignment.setAssignId(clueId);
        assignment.setType(TienChinConstants.CLUE_TYPE);
        assignment.setUserName(SecurityUtils.getUsername());
        assignment.setUserId(SecurityUtils.getUserId());
        assignment.setDeptId(SecurityUtils.getDeptId());
        assignmentService.assignClue(assignment);
        return AjaxResult.success("领取成功，请在 " + nextTime + " 之前完成首次跟进");
    }

    @Override
    public List<ClueSummary> selectClueTransferList(ClueVO clueVO) {
        return clueMapper.selectClueTransferList(clueVO);
    }

    @Override
    public List<Map<String, Object>> selectAssigneeList() {
        return clueMapper.selectAssigneeList();
    }

    @Override
    @Transactional
    public AjaxResult transferClue(Integer clueId, Long userId, String userName, Long deptId) {
        if (userId == null || !StringUtils.hasText(userName)) {
            return AjaxResult.error("请选择要转派给的用户");
        }
        Clue clue = getById(clueId);
        if (clue == null || Integer.valueOf(1).equals(clue.getDelFlag())) {
            return AjaxResult.error("线索不存在或已删除");
        }
        Integer status = clue.getStatus();
        if (status == null || status == TienChinConstants.CLUE_INVALIDATE) {
            return AjaxResult.error("伪线索不能转派，请先重新激活");
        }
        // 1. 更新线索：状态回到“已分配”，清掉待转派标记，并重算下次跟进时间
        LocalDateTime nextTime = LocalDateTime.now().plusHours(TienChinConstants.NEXT_FOLLOW_TIME);
        int rows = clueMapper.transferClue(clueId, SecurityUtils.getUsername(), nextTime);
        if (rows == 0) {
            return AjaxResult.error("线索状态已变化，请刷新后重试");
        }
        // 2. 生成新的分配记录，旧记录由 assignClue 统一置为历史
        Assignment assignment = new Assignment();
        assignment.setAssignId(clueId);
        assignment.setType(TienChinConstants.CLUE_TYPE);
        assignment.setUserId(userId);
        assignment.setUserName(userName);
        assignment.setDeptId(deptId == null ? TienChinConstants.ADMIN_DEPT_ID : deptId);
        assignment.setRemark("转派");
        assignmentService.assignClue(assignment);
        return AjaxResult.success("转派成功，请在 " + nextTime + " 之前完成首次跟进");
    }
}
