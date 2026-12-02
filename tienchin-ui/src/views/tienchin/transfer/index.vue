<template>
    <div class="app-container">
        <el-alert
            title="转派管理：把线索的归属从一名坐席改到另一名坐席，旧归属自动转为历史记录，线索状态回到“已分配”。"
            type="info"
            :closable="false"
            class="mb8"
        />

        <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
            <el-form-item label="客户姓名" prop="name">
                <el-input v-model="queryParams.name" placeholder="请输入客户姓名" clearable
                          @keyup.enter="handleQuery"/>
            </el-form-item>
            <el-form-item label="客户手机" prop="phone">
                <el-input v-model="queryParams.phone" placeholder="请输入客户手机号码" clearable
                          @keyup.enter="handleQuery"/>
            </el-form-item>
            <el-form-item label="归属人" prop="owner">
                <el-input v-model="queryParams.owner" placeholder="请输入归属人" clearable
                          @keyup.enter="handleQuery"/>
            </el-form-item>
            <el-form-item label="线索状态" prop="status">
                <el-select v-model="queryParams.status" placeholder="线索状态" clearable>
                    <el-option
                        v-for="cs in clue_status"
                        :key="cs.value"
                        :label="cs.label"
                        :value="cs.value"
                    />
                </el-select>
            </el-form-item>
            <el-form-item>
                <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
                <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            </el-form-item>
        </el-form>

        <el-row :gutter="10" class="mb8">
            <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
        </el-row>

        <el-table v-loading="loading" :data="transferList">
            <el-table-column label="线索编号" prop="clueId" width="100"/>
            <el-table-column label="客户姓名" prop="name" min-width="110"/>
            <el-table-column label="客户手机" prop="phone" width="140"/>
            <el-table-column label="渠道来源" prop="channelName" min-width="110"/>
            <el-table-column label="当前归属" prop="owner" min-width="110">
                <template #default="scope">
                    <span>{{ scope.row.owner || '—' }}</span>
                </template>
            </el-table-column>
            <el-table-column label="线索状态" width="120">
                <template #default="scope">
                    <dict-tag :options="clue_status" :value="scope.row.status"/>
                </template>
            </el-table-column>
            <el-table-column label="待转派" width="110">
                <template #default="scope">
                    <el-tag v-if="scope.row.transfer" type="warning" size="small">待重新派</el-tag>
                    <span v-else>—</span>
                </template>
            </el-table-column>
            <el-table-column label="下次跟进时间" width="170">
                <template #default="scope">
                    <span>{{ parseTime(scope.row.nextTime) }}</span>
                </template>
            </el-table-column>
            <el-table-column label="操作" width="110" fixed="right">
                <template #default="scope">
                    <el-button
                        type="primary"
                        link
                        icon="Switch"
                        @click="handleTransfer(scope.row)"
                        v-hasPermi="['tienchin:clue:transfer']"
                    >转派
                    </el-button>
                </template>
            </el-table-column>
        </el-table>

        <pagination
            v-show="total > 0"
            :total="total"
            v-model:page="queryParams.pageNum"
            v-model:limit="queryParams.pageSize"
            @pagination="getList"
        />

        <el-dialog title="转派线索" v-model="transferOpen" width="520px" append-to-body>
            <el-form ref="transferRef" :model="transferForm" :rules="transferRules" label-width="90px">
                <el-form-item label="客户">
                    <span>{{ transferForm.customer }}</span>
                </el-form-item>
                <el-form-item label="当前归属">
                    <span>{{ transferForm.oldOwner || '—' }}</span>
                </el-form-item>
                <el-form-item label="转派给" prop="assignee">
                    <el-select
                        v-model="transferForm.assignee"
                        placeholder="请选择坐席"
                        filterable
                        style="width: 320px"
                        @change="assigneeChange"
                    >
                        <el-option
                            v-for="u in userList"
                            :key="u.userId"
                            :label="u.nickName + '（' + (u.deptName || '未分配部门') + '）'"
                            :value="{userId: u.userId, userName: u.userName, nickName: u.nickName, deptId: u.deptId}"
                        />
                    </el-select>
                </el-form-item>
            </el-form>
            <template #footer>
                <div class="dialog-footer">
                    <el-button type="primary" :loading="submitLoading" @click="submitTransfer">确 定</el-button>
                    <el-button @click="transferOpen = false">取 消</el-button>
                </div>
            </template>
        </el-dialog>
    </div>
</template>

<script setup name="ClueTransfer">
    import {getCurrentInstance, reactive, ref} from 'vue'
    import {listClueTransfer, listTransferUsers, transferClue} from '@/api/tienchin/clue'

    const {proxy} = getCurrentInstance()
    const {clue_status} = proxy.useDict('clue_status')

    const transferList = ref([])
    const userList = ref([])
    const loading = ref(true)
    const showSearch = ref(true)
    const total = ref(0)
    const transferOpen = ref(false)
    const submitLoading = ref(false)

    const queryParams = reactive({
        pageNum: 1,
        pageSize: 10,
        name: undefined,
        phone: undefined,
        owner: undefined,
        status: undefined
    })

    const transferForm = reactive({
        clueId: undefined,
        customer: undefined,
        oldOwner: undefined,
        assignee: undefined,
        userId: undefined,
        userName: undefined,
        deptId: undefined
    })

    const transferRules = {
        assignee: [{required: true, message: '请选择要转派给的用户', trigger: 'change'}]
    }

    /** 查询转派列表 */
    function getList() {
        loading.value = true
        listClueTransfer(queryParams).then(response => {
            transferList.value = response.rows
            total.value = response.total
            loading.value = false
        })
    }

    /** 查询可转派的坐席 */
    function getUsers() {
        listTransferUsers().then(response => {
            userList.value = response.data
        })
    }

    /** 搜索 */
    function handleQuery() {
        queryParams.pageNum = 1
        getList()
    }

    /** 重置 */
    function resetQuery() {
        proxy.resetForm('queryRef')
        handleQuery()
    }

    /** 打开转派弹窗 */
    function handleTransfer(row) {
        transferForm.clueId = row.clueId
        transferForm.customer = row.name + '（' + row.phone + '）'
        transferForm.oldOwner = row.owner
        transferForm.assignee = undefined
        transferForm.userId = undefined
        transferForm.userName = undefined
        transferForm.deptId = undefined
        transferOpen.value = true
    }

    /** 选择坐席 */
    function assigneeChange(data) {
        transferForm.userId = data.userId
        transferForm.userName = data.userName
        transferForm.deptId = data.deptId
    }

    /** 提交转派 */
    function submitTransfer() {
        proxy.$refs['transferRef'].validate(valid => {
            if (!valid) {
                return
            }
            submitLoading.value = true
            transferClue(transferForm.clueId, {
                userId: transferForm.userId,
                userName: transferForm.userName,
                deptId: transferForm.deptId
            }).then(res => {
                proxy.$modal.msgSuccess(res.msg || '转派成功')
                transferOpen.value = false
                getList()
            }).finally(() => {
                submitLoading.value = false
            })
        })
    }

    getUsers()
    getList()
</script>

