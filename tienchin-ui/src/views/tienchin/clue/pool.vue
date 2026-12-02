<template>
  <div class="app-container">
    <el-alert
        title="公海线索：超过保护期未跟进的线索会自动回收到这里，任何有领取权限的人都可以重新领取跟进。"
        type="info"
        :closable="false"
        class="mb8"
    />

    <el-form :model="queryParams" ref="queryRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="客户姓名" prop="name">
        <el-input v-model="queryParams.name" placeholder="请输入客户姓名" clearable @keyup.enter="handleQuery"/>
      </el-form-item>
      <el-form-item label="客户手机" prop="phone">
        <el-input v-model="queryParams.phone" placeholder="请输入客户手机号码" clearable @keyup.enter="handleQuery"/>
      </el-form-item>
      <el-form-item label="渠道来源" prop="channelId">
        <el-select v-model="queryParams.channelId" placeholder="渠道来源" clearable>
          <el-option
              v-for="cl in channelList"
              :key="cl.channelId"
              :label="cl.channelName"
              :value="cl.channelId"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
            type="warning"
            plain
            icon="RefreshRight"
            @click="handleRecycle"
            v-hasPermi="['tienchin:clue:pool']"
        >立即回收
        </el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="poolList">
      <el-table-column label="线索编号" prop="clueId" width="100"/>
      <el-table-column label="客户姓名" prop="name" min-width="110"/>
      <el-table-column label="客户手机" prop="phone" width="140"/>
      <el-table-column label="渠道来源" prop="channelName" min-width="110"/>
      <el-table-column label="创建人" prop="createBy" min-width="100"/>
      <el-table-column label="创建时间" prop="createTime" width="170"/>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="scope">
          <el-button
              type="primary"
              link
              icon="Pointer"
              @click="handleClaim(scope.row)"
              v-hasPermi="['tienchin:clue:pool']"
          >领取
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
  </div>
</template>

<script setup name="CluePool">
import {getCurrentInstance, reactive, ref} from 'vue'
import {claimClue, listChannels, listCluePool, recycleCluePool} from '@/api/tienchin/clue'

const {proxy} = getCurrentInstance()

const poolList = ref([])
const channelList = ref([])
const loading = ref(true)
const showSearch = ref(true)
const total = ref(0)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  name: undefined,
  phone: undefined,
  channelId: undefined
})

/** 查询公海线索列表 */
function getList() {
  loading.value = true
  listCluePool(queryParams).then(response => {
    poolList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 查询渠道列表 */
function getAllChannels() {
  listChannels().then(response => {
    channelList.value = response.data
  })
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.pageNum = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  proxy.resetForm("queryRef")
  handleQuery()
}

/** 领取公海线索 */
function handleClaim(row) {
  proxy.$modal.confirm('确认领取客户「' + row.name + '」这条线索吗？').then(() => {
    return claimClue(row.clueId)
  }).then(res => {
    proxy.$modal.msgSuccess(res.msg || "领取成功")
    getList()
  }).catch(() => {
  })
}

/** 手动触发回收（定时任务每天也会自动执行一次） */
function handleRecycle() {
  proxy.$modal.confirm('确认立即执行一次公海回收吗？超过保护期未跟进的线索会被回收到公海。').then(() => {
    return recycleCluePool(7)
  }).then(res => {
    proxy.$modal.msgSuccess(res.msg || "回收完成")
    getList()
  }).catch(() => {
  })
}

getAllChannels()
getList()
</script>
