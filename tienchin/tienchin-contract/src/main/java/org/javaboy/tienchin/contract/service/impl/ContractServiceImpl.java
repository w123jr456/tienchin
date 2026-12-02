package org.javaboy.tienchin.contract.service.impl;

import com.aspose.words.Document;
import com.aspose.words.PdfCompliance;
import com.aspose.words.PdfSaveOptions;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.runtime.Execution;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.flowable.variable.api.history.HistoricVariableInstance;
import org.javaboy.tienchin.business.domain.Business;
import org.javaboy.tienchin.business.service.IBusinessService;
import org.javaboy.tienchin.common.constant.TienChinConstants;
import org.javaboy.tienchin.common.core.domain.AjaxResult;
import org.javaboy.tienchin.common.core.domain.UploadFileResp;
import org.javaboy.tienchin.common.utils.SecurityUtils;
import org.javaboy.tienchin.common.utils.StringUtils;
import org.javaboy.tienchin.common.utils.sign.Base64;
import org.javaboy.tienchin.contract.domain.Contract;
import org.javaboy.tienchin.contract.domain.vo.ContractApproveInfo;
import org.javaboy.tienchin.contract.domain.vo.ContractInfo;
import org.javaboy.tienchin.contract.domain.vo.ContractSummary;
import org.javaboy.tienchin.contract.mapper.ContractMapper;
import org.javaboy.tienchin.contract.service.IContractService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.javaboy.tienchin.course.domain.Course;
import org.javaboy.tienchin.course.service.ICourseService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.*;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.*;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author javaboy
 * @since 2023-02-22
 */
@Service
public class ContractServiceImpl extends ServiceImpl<ContractMapper, Contract> implements IContractService {

    private static final Logger log = LoggerFactory.getLogger(ContractServiceImpl.class);

    @Autowired
    IBusinessService businessService;
    @Autowired
    ICourseService courseService;
    @Autowired
    ContractMapper contractMapper;

    @Autowired
    RuntimeService runtimeService;

    @Autowired
    TaskService taskService;

    @Autowired
    HistoryService historyService;

    @Value("${tienchin.contract.file}")
    String contractFolder;

    SimpleDateFormat sdf = new SimpleDateFormat("/yyyy/MM/dd/");

    @Override
    public AjaxResult uploadContractFile(HttpServletRequest req, MultipartFile file) {
        String format = sdf.format(new Date());
        String fileDir = contractFolder + format;
        File dir = new File(fileDir);
        if (!dir.exists()) {
            //如果文件夹不存在，那么就将文件夹创建出来
            dir.mkdirs();
        }
        //获取原始文件名
        String originalFilename = file.getOriginalFilename();
        //新的文件名
        String newName = UUID.randomUUID().toString() + "-" + originalFilename;
        try {
            file.transferTo(new File(dir, newName));
            String url = req.getScheme() + "://"
                    + req.getServerName() + ":"
                    + req.getServerPort()
                    + req.getContextPath()
                    + "/tienchin/contract/views"
                    + format + newName;
            UploadFileResp resp = new UploadFileResp();
            resp.setName(originalFilename);
            resp.setUrl(url);
            return AjaxResult.success(resp);
        } catch (IOException e) {
//            throw new RuntimeException(e);
        }
        return AjaxResult.error("文件上传失败");
    }

    @Override
    public AjaxResult deleteContractFile(String year, String month, String day, String name) {
        String fileName = contractFolder + File.separator + year + File.separator + month + File.separator + day + File.separator + name;
        File file = new File(fileName);
        boolean delete = file.delete();
        return delete ? AjaxResult.success("删除成功") : AjaxResult.error("删除失败");
    }

    @Transactional
    @Override
    public AjaxResult addContract(Contract contract) {
        //1. 向合同表中添加数据
        //1.1 查询商机 ID 并设置
        QueryWrapper<Business> qw = new QueryWrapper<>();
        qw.lambda().eq(Business::getPhone, contract.getPhone()).orderByDesc(Business::getCreateTime);
        List<Business> list = businessService.list(qw);
        Integer businessId = list.get(0).getBusinessId();
        contract.setBusinessId(businessId);
        //1.2 查询课程价格并设置
        QueryWrapper<Course> cqw = new QueryWrapper<>();
        cqw.lambda().eq(Course::getCourseId, contract.getCourseId());
        Course c = courseService.getOne(cqw);
        contract.setCoursePrice(c.getPrice());
        //1.3 设置通用属性
        contract.setCreateBy(SecurityUtils.getUsername());
        contract.setCreateTime(LocalDateTime.now());
        contract.setDelFlag(0);
        contract.setStatus(TienChinConstants.CONTRACT_UNAPPROVE);
        save(contract);
        //2。 启动流程
        //启动流程
        Map<String, Object> pivars = new HashMap<>();
        pivars.put("currentUser", SecurityUtils.getUsername());
        ProcessInstance processInstance = runtimeService.startProcessInstanceByKey(TienChinConstants.CONTRACT_PROCESS_DEFINITION_ID, pivars);
        Map<String, Object> vars = new HashMap<>();
        vars.put("contractId", contract.getContractId());
        vars.put("approveUser", contract.getApproveUserName());
        vars.put("approveUserId", contract.getApproveUserId());
        Task task = taskService.createTaskQuery().processInstanceId(processInstance.getId()).singleResult();
        taskService.complete(task.getId(), vars);
        //3。更新合同信息
        contract.setProcessInstanceId(processInstance.getProcessInstanceId());
        updateById(contract);
        return AjaxResult.success("提交成功");
    }

    @Override
    public AjaxResult geContractInfoPhone(String phone) {
        List<ContractInfo> list = contractMapper.geContractInfoPhone(phone);
        if (list != null && list.size() > 0) {
            ContractInfo contractInfo = list.get(0);
            return AjaxResult.success(contractInfo);
        } else {
            return AjaxResult.error("手机号码输入错误，客户不存在");
        }
    }

    @Override
    public List<ContractSummary> getUnapproveTask() {
        List<ContractSummary> result = new ArrayList<>();
        //查询当前用户需要处理的任务
        List<Task> list = taskService.createTaskQuery().taskAssignee(SecurityUtils.getUsername())
                .processDefinitionKey(TienChinConstants.CONTRACT_PROCESS_DEFINITION_ID)
                .active().orderByTaskCreateTime().desc().list();
        for (Task task : list) {
            String taskId = task.getId();
            Integer contractId = (Integer) taskService.getVariable(task.getId(), "contractId");
            String reason = (String) taskService.getVariable(task.getId(), "reason");
            ContractSummary summary = new ContractSummary();
            Contract contract = getById(contractId);
            BeanUtils.copyProperties(contract, summary);
            summary.setTaskId(taskId);
            summary.setReason(reason);
            result.add(summary);
        }
        return result;
    }

    @Override
    public AjaxResult getContractById(Integer contractId) {
        Contract contract = getById(contractId);
        return AjaxResult.success(contract);
    }

    @Override
    public AjaxResult showContractPDF(String year, String month, String day, String name) {
        // 1. 参数与路径安全校验
        String paramError = checkPathParams(year, month, day, name);
        if (paramError != null) {
            return AjaxResult.error(paramError);
        }
        // 2. 源文件存在性与内容校验
        String docFilePath = contractFolder + File.separator + year + File.separator + month + File.separator + day + File.separator + name;
        File docFile = new File(docFilePath);
        String fileError = checkSourceFile(docFile, docFilePath);
        if (fileError != null) {
            return AjaxResult.error(fileError);
        }
        // 3. 计算 PDF 缓存路径（按扩展名截断，避免整段路径被 replace 误伤）
        String pdfFilePath = resolvePdfPath(docFilePath, name);
        if (pdfFilePath == null) {
            return AjaxResult.error("暂不支持预览该类型的合同文件：" + name);
        }
        File pdfFile = new File(pdfFilePath);
        try {
            // 4. 没有可用的 PDF 缓存时才转换
            ensurePdf(pdfFile, docFilePath);
            // 5. 转换后再次校验，防止转换静默失败后读到空文件
            if (isEmptyFile(pdfFile)) {
                log.warn("合同预览失败：转换后的 PDF 为空，path={}", pdfFilePath);
                return AjaxResult.error("合同文件转换失败，生成的 PDF 为空，请检查合同文件内容");
            }
            return AjaxResult.success(readAsBase64(pdfFile));
        } catch (Exception e) { // NOPMD - Aspose 的 Document 构造器声明抛出受检 Exception，只能按 Exception 捕获
            // 6. 转换异常只记日志，前端得到可读提示，不暴露底层异常细节
            log.error("合同预览异常，path={}", docFilePath, e);
            return AjaxResult.error("合同文件转换失败，请稍后重试或联系管理员");
        }
    }

    /**
     * 校验四个路径参数：为空或含目录穿越字符时返回错误提示，校验通过返回 null。
     */
    private static String checkPathParams(String year, String month, String day, String name) {
        if (StringUtils.isEmpty(year) || StringUtils.isEmpty(month) || StringUtils.isEmpty(day) || StringUtils.isEmpty(name)) {
            return "合同文件路径不完整，无法预览";
        }
        if (name.contains("..") || name.contains("/") || name.contains("\\")) {
            return "非法的合同文件名，无法预览";
        }
        return null;
    }

    /**
     * 校验源文件是否存在且非空，不通过时返回业务提示。
     */
    private static String checkSourceFile(File docFile, String docFilePath) {
        if (!docFile.exists() || !docFile.isFile()) {
            log.warn("合同预览失败：原件不存在，path={}", docFilePath);
            return "合同原件不存在，可能已被删除或迁移，请重新上传后再预览";
        }
        if (isEmptyFile(docFile)) {
            log.warn("合同预览失败：原件内容为空，path={}", docFilePath);
            return "合同原件内容为空，无法预览，请重新上传";
        }
        return null;
    }

    /**
     * 按扩展名计算 PDF 缓存路径，不支持的类型返回 null。
     */
    private String resolvePdfPath(String docFilePath, String name) {
        String lowerName = name.toLowerCase(Locale.ROOT);
        if (lowerName.endsWith(".pdf")) {
            return docFilePath;
        }
        if (lowerName.endsWith(".docx")) {
            return docFilePath.substring(0, docFilePath.length() - 5) + ".pdf";
        }
        if (lowerName.endsWith(".doc")) {
            return docFilePath.substring(0, docFilePath.length() - 4) + ".pdf";
        }
        return null;
    }

    /**
     * 文件是否为空：不存在也按空处理，避免重复写 exists + length 两段判断。
     */
    private static boolean isEmptyFile(File file) {
        return !file.exists() || file.length() == 0L;
    }

    /**
     * 仅当 PDF 缓存缺失或为空时才做一次转换。
     */
    private void ensurePdf(File pdfFile, String docFilePath) {
        if (!isEmptyFile(pdfFile)) {
            return;
        }
        try {
            Document doc = new Document(docFilePath);
            PdfSaveOptions options = new PdfSaveOptions();
            options.setCompliance(PdfCompliance.PDF_17);
            doc.save(pdfFile.getPath(), options);
        } catch (Exception e) { // NOPMD - Aspose 转换抛出的受检异常统一转成运行时异常，由调用方统一提示
            throw new IllegalStateException("合同文件转换失败：" + docFilePath, e);
        }
    }

    /**
     * 读取 PDF 并转 Base64，用 NIO 替代 FileInputStream。
     */
    private static String readAsBase64(File pdfFile) throws IOException {
        return Base64.encode(Files.readAllBytes(pdfFile.toPath()));
    }

    @Override
    public List<ContractSummary> getCommittedTask() {
        List<ContractSummary> result = new ArrayList<>();
        //查询当前用户已经提交的任务
        List<Execution> list = runtimeService.createExecutionQuery().variableValueEquals("currentUser", SecurityUtils.getUsername()).processDefinitionKey(TienChinConstants.CONTRACT_PROCESS_DEFINITION_ID).list();
        for (Execution e : list) {
            String eId = e.getId();
            Integer contractId = (Integer) runtimeService.getVariable(e.getId(), "contractId");
            String reason = (String) runtimeService.getVariable(e.getId(), "reason");
            ContractSummary summary = new ContractSummary();
            Contract contract = getById(contractId);
            BeanUtils.copyProperties(contract, summary);
            summary.setTaskId(eId);
            summary.setReason(reason);
            result.add(summary);
        }
        return result;
    }

    @Override
    public AjaxResult approveOrReject(ContractApproveInfo contractApproveInfo) {
        //流程审批
        Map<String, Object> vars = new HashMap<>();
        vars.put("approve", contractApproveInfo.getApprove());
        vars.put("reason", contractApproveInfo.getReason());
        taskService.complete(contractApproveInfo.getTaskId(), vars);
        //修改合同表中关于这条合同记录的状态
        UpdateWrapper<Contract> uw = new UpdateWrapper<>();
        if (contractApproveInfo.getApprove()) {
            uw.lambda().set(Contract::getStatus, TienChinConstants.CONTRACT_APPROVED).eq(Contract::getContractId, contractApproveInfo.getContractId());
        } else {
            uw.lambda().set(Contract::getStatus, TienChinConstants.CONTRACT_REJECT).eq(Contract::getContractId, contractApproveInfo.getContractId());
        }
        update(uw);
        return AjaxResult.success("审批完成");
    }

    @Override
    public List<ContractSummary> approvedTask() {
        List<ContractSummary> result = new ArrayList<>();
        List<HistoricProcessInstance> list = historyService.createHistoricProcessInstanceQuery().variableValueEquals("currentUser", SecurityUtils.getUsername()).finished().list();
        for (HistoricProcessInstance hpi : list) {
            List<HistoricVariableInstance> varList = historyService.createHistoricVariableInstanceQuery().processInstanceId(hpi.getId()).list();
            Integer contractId = null;
            String reason = null;
            for (HistoricVariableInstance hvi : varList) {
                if ("contractId".equals(hvi.getVariableName())) {
                    contractId = (Integer) hvi.getValue();
                } else if ("reason".equals(hvi.getVariableName())) {
                    reason = (String) hvi.getValue();
                }
            }
            Contract contract = getById(contractId);
            ContractSummary summary = new ContractSummary();
            BeanUtils.copyProperties(contract, summary);
            summary.setReason(reason);
            result.add(summary);
        }
        return result;
    }

    @Override
    public AjaxResult updateContract(Contract contract) {
        //1. 向合同表中更新数据
        //设置通用属性
        contract.setUpdateBy(SecurityUtils.getUsername());
        contract.setUpdateTime(LocalDateTime.now());
        contract.setStatus(TienChinConstants.CONTRACT_UNAPPROVE);
        updateById(contract);
        //2。 提交流程
        //启动流程
        Map<String, Object> vars = new HashMap<>();
        vars.put("currentUser", SecurityUtils.getUsername());
        vars.put("contractId", contract.getContractId());
        vars.put("approveUser", contract.getApproveUserName());
        vars.put("approveUserId", contract.getApproveUserId());
        Task task = taskService.createTaskQuery().processInstanceId(contract.getProcessInstanceId()).active().singleResult();
        taskService.complete(task.getId(), vars);
        return AjaxResult.success("提交成功");
    }
}