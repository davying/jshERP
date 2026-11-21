<template>
  <a-row :gutter="24">
    <a-col :md="24">
      <a-card :style="cardStyle" :bordered="false">
        <a-tabs v-model="activeTab" @change="onTabChange">
          <a-tab-pane key="all" tab="全部"></a-tab-pane>
          <a-tab-pane key="referenced" tab="已引用"></a-tab-pane>
          <a-tab-pane key="orphan" tab="未引用(孤岛)"></a-tab-pane>
        </a-tabs>

        <div v-if="summary" style="margin-bottom: 12px; color: #666">
          合计 <b>{{ summary.totalCount || 0 }}</b> 个，
          已引用 <b>{{ summary.referencedCount || 0 }}</b>，
          未引用 <b style="color:#cf1322">{{ summary.orphanCount || 0 }}</b>
          （约 {{ formatSize(summary.orphanSize) }}），
          总占用 {{ formatSize(summary.totalSize) }}；
          孤岛保护期 {{ summary.protectHours || 24 }} 小时内不建议删
        </div>

        <div class="table-page-search-wrapper">
          <a-form layout="inline" @keyup.enter.native="searchQuery">
            <a-row :gutter="24">
              <a-col :md="6" :sm="24">
                <a-form-item label="附件名" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-input placeholder="附件名关键字" v-model="queryParam.fileName"></a-input>
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <a-form-item label="单据编号" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-input placeholder="仅对已引用生效" v-model="queryParam.number"></a-input>
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <a-form-item label="单据状态" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-select v-model="queryParam.status" placeholder="全部状态" allowClear>
                    <a-select-option value="0">暂存</a-select-option>
                    <a-select-option value="9">业务员已提交</a-select-option>
                    <a-select-option value="4">仓库已提交</a-select-option>
                    <a-select-option value="1">财务已归档</a-select-option>
                  </a-select>
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <a-form-item label="存放位置" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-select v-model="queryParam.location" placeholder="全部位置" allowClear>
                    <a-select-option value="active">在用目录</a-select-option>
                    <a-select-option value="archive">归档目录</a-select-option>
                    <a-select-option value="orphan">隔离目录</a-select-option>
                    <a-select-option value="other">其他业务目录</a-select-option>
                  </a-select>
                </a-form-item>
              </a-col>
              <a-col :md="8" :sm="24">
                <a-form-item label="文件日期" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-range-picker
                    style="width: 100%"
                    v-model="createTimeRange"
                    format="YYYY-MM-DD"
                    :placeholder="['开始日期', '结束日期']"
                    @change="onDateChange"
                  />
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <span class="table-page-search-submitButtons">
                  <a-button type="primary" @click="searchQuery">查询</a-button>
                  <a-button style="margin-left: 8px" @click="handleSearchReset">重置</a-button>
                </span>
              </a-col>
            </a-row>
          </a-form>
        </div>

        <div class="table-operator" style="margin-bottom: 12px">
          <a-button icon="folder-open" :disabled="!selectedRowKeys.length" @click="batchMove">移到归档目录</a-button>
          <a-button type="danger" icon="delete" style="margin-left: 8px" :disabled="!selectedRowKeys.length" @click="batchDelete">删除</a-button>
          <span style="margin-left: 12px; color: #999">
            以磁盘为准：关页未保存的上传、改单丢弃的图会出现在「未引用」
          </span>
        </div>

        <a-table
          ref="table"
          bordered
          size="middle"
          rowKey="rowKey"
          :columns="columns"
          :dataSource="dataSource"
          :pagination="ipagination"
          :scroll="scroll"
          :loading="loading"
          :rowSelection="{selectedRowKeys: selectedRowKeys, onChange: onSelectChange}"
          @change="handleTableChange">
          <span slot="filePath" slot-scope="text">
            <j-ellipsis :value="text" :length="42"/>
          </span>
          <span slot="fileSize" slot-scope="text">
            {{ formatSize(text) }}
          </span>
          <span slot="referenced" slot-scope="text">
            <a-tag :color="text ? 'green' : 'red'">{{ text ? '已引用' : '未引用' }}</a-tag>
          </span>
          <span slot="location" slot-scope="text">
            {{ locationText(text) }}
          </span>
          <span slot="preview" slot-scope="text, record">
            <a v-if="record.fileExists && isImage(record.fileName)" @click="handlePreview(record)">预览</a>
            <a v-else-if="record.fileExists" :href="fileUrl(record.filePath)" target="_blank">下载</a>
            <span v-else style="color:#999">缺失</span>
          </span>
          <span slot="action" slot-scope="text, record">
            <a v-if="record.location==='active'" @click="moveOne(record)">移目录</a>
            <a-divider v-if="record.location==='active'" type="vertical"/>
            <a-popconfirm :title="deleteTip(record)" @confirm="() => deleteOne(record)">
              <a>删除</a>
            </a-popconfirm>
          </span>
        </a-table>

        <a-modal :visible="previewVisible" :footer="null" @cancel="previewVisible=false" :width="900">
          <img v-if="previewImage" alt="preview" style="width: 100%" :src="previewImage"/>
        </a-modal>
      </a-card>
    </a-col>
  </a-row>
</template>

<script>
  import { JeecgListMixin } from '@/mixins/JeecgListMixin'
  import JEllipsis from '@/components/jeecg/JEllipsis'
  import { getAction, getFileAccessHttpUrl, postAction } from '@/api/manage'

  export default {
    name: 'AttachmentList',
    mixins: [JeecgListMixin],
    components: { JEllipsis },
    data () {
      return {
        activeTab: 'all',
        summary: null,
        previewVisible: false,
        previewImage: '',
        createTimeRange: [],
        queryParam: {
          number: '',
          fileName: '',
          status: undefined,
          location: undefined,
          refStatus: undefined,
          beginTime: '',
          endTime: '',
          protectHours: '24'
        },
        columns: [
          {
            title: '#',
            dataIndex: '',
            key: 'rowIndex',
            width: 45,
            align: 'center',
            customRender: function (t, r, index) {
              return parseInt(index) + 1
            }
          },
          { title: '引用', dataIndex: 'referenced', scopedSlots: { customRender: 'referenced' }, width: 80 },
          { title: '位置', dataIndex: 'location', scopedSlots: { customRender: 'location' }, width: 90 },
          { title: '附件名', dataIndex: 'fileName', width: 160 },
          { title: '相对路径', dataIndex: 'filePath', scopedSlots: { customRender: 'filePath' }, width: 240 },
          { title: '大小', dataIndex: 'fileSize', scopedSlots: { customRender: 'fileSize' }, width: 90 },
          { title: '文件时间', dataIndex: 'fileTime', width: 160 },
          { title: '单据编号', dataIndex: 'number', width: 130 },
          { title: '单据状态', dataIndex: 'statusName', width: 100 },
          { title: '查看', dataIndex: 'preview', scopedSlots: { customRender: 'preview' }, width: 70 },
          { title: '操作', dataIndex: 'action', scopedSlots: { customRender: 'action' }, width: 120 }
        ],
        labelCol: { span: 5 },
        wrapperCol: { span: 18, offset: 1 },
        url: {
          list: '/attachment/list',
          move: '/attachment/moveToArchiveDir',
          delete: '/attachment/delete'
        }
      }
    },
    methods: {
      // 覆盖 mixin：带上 summary
      loadData (arg) {
        if (!this.url.list) {
          this.$message.error('请设置url.list属性!')
          return
        }
        if (arg === 1) {
          this.ipagination.current = 1
        }
        const params = this.getQueryParams()
        this.loading = true
        getAction(this.url.list, params).then((res) => {
          if (res.code === 200) {
            this.dataSource = res.data.rows || []
            this.ipagination.total = res.data.total || 0
            this.summary = res.data.summary || null
          } else if (res.code === 510) {
            this.$message.warning(res.data)
          } else if (res.code === 500) {
            this.$message.warning(res.data || '查询失败')
          }
          this.loading = false
        }).catch(() => {
          this.loading = false
        })
      },
      onTabChange (key) {
        if (key === 'all') {
          this.queryParam.refStatus = undefined
        } else {
          this.queryParam.refStatus = key
        }
        this.onClearSelected()
        this.loadData(1)
      },
      handleSearchReset () {
        const refStatus = this.activeTab === 'all' ? undefined : this.activeTab
        this.createTimeRange = []
        this.queryParam = {
          number: '',
          fileName: '',
          status: undefined,
          location: undefined,
          refStatus: refStatus,
          beginTime: '',
          endTime: '',
          protectHours: '24'
        }
        this.loadData(1)
      },
      onDateChange (value, dateString) {
        this.createTimeRange = value || []
        this.queryParam.beginTime = dateString[0] || ''
        this.queryParam.endTime = dateString[1] || ''
      },
      formatSize (size) {
        if (!size && size !== 0) return '-'
        const n = Number(size)
        if (n < 1024) return n + ' B'
        if (n < 1024 * 1024) return (n / 1024).toFixed(1) + ' KB'
        return (n / 1024 / 1024).toFixed(2) + ' MB'
      },
      locationText (loc) {
        if (loc === 'active') return '在用'
        if (loc === 'archive') return '归档'
        if (loc === 'orphan') return '隔离'
        if (loc === 'other') return '其他'
        return loc || '-'
      },
      isImage (name) {
        if (!name) return false
        const lower = name.toLowerCase()
        return ['.jpg', '.jpeg', '.png', '.gif', '.webp', '.bmp'].some(ext => lower.endsWith(ext))
      },
      fileUrl (path) {
        return getFileAccessHttpUrl('systemConfig/static/' + path)
      },
      handlePreview (record) {
        this.previewImage = this.fileUrl(record.filePath)
        this.previewVisible = true
      },
      deleteTip (record) {
        if (!record.referenced && record.inProtectWindow) {
          return '该未引用文件仍在 24 小时保护期内，可能是正在编辑未保存的上传。确定删除？'
        }
        if (record.referenced) {
          return '将删除文件并清理单据附件引用，订单本身保留。确定？'
        }
        return '确定删除该未引用附件？'
      },
      selectedItems () {
        return this.selectionRows.map(r => ({ headId: r.headId, filePath: r.filePath }))
      },
      moveOne (record) {
        this.doPost(this.url.move, [{ headId: record.headId, filePath: record.filePath }], '确认移到归档目录？')
      },
      deleteOne (record) {
        this.doPost(this.url.delete, [{ headId: record.headId, filePath: record.filePath }])
      },
      batchMove () {
        if (!this.selectionRows.length) {
          this.$message.warning('请先选择附件')
          return
        }
        const invalid = this.selectionRows.filter(r => r.location !== 'active')
        if (invalid.length) {
          this.$message.warning('只能移动「在用目录」中的文件')
          return
        }
        this.doPost(this.url.move, this.selectedItems(), '确认将选中附件移到归档目录？')
      },
      batchDelete () {
        if (!this.selectionRows.length) {
          this.$message.warning('请先选择附件')
          return
        }
        const protectedOrphans = this.selectionRows.filter(r => !r.referenced && r.inProtectWindow)
        const that = this
        let content = '将删除选中文件；已引用的会同步清理单据附件字段，订单保留。'
        if (protectedOrphans.length) {
          content += `其中 ${protectedOrphans.length} 个未引用文件仍在保护期内，请确认不是正在编辑的上传。`
        }
        this.$confirm({
          title: '确认删除',
          content,
          onOk () {
            return that.doPost(that.url.delete, that.selectedItems())
          }
        })
      },
      doPost (url, items, confirmText) {
        const that = this
        const run = () => {
          that.loading = true
          return postAction(url, { items }).then((res) => {
            if (res.code === 200) {
              that.$message.success(res.data || '操作成功')
              that.loadData()
              that.onClearSelected()
            } else {
              that.$message.warning(res.data || '操作失败')
            }
          }).finally(() => {
            that.loading = false
          })
        }
        if (confirmText) {
          this.$confirm({
            title: '确认操作',
            content: confirmText,
            onOk: run
          })
          return
        }
        return run()
      }
    }
  }
</script>

<style scoped>
  @import '~@assets/less/common.less'
</style>
