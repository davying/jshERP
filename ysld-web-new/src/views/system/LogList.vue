<template>
  <a-row :gutter="24">
    <a-col :md="24">
      <a-card :style="cardStyle" :bordered="false">
        <!-- 查询区域 -->
        <div class="table-page-search-wrapper">
          <a-form layout="inline" @keyup.enter.native="searchQuery">
            <a-row :gutter="24">
              <a-col :md="6" :sm="24">
                <a-form-item label="操作模块" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-input placeholder="请输入操作模块" v-model="queryParam.operation"></a-input>
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <a-form-item label="操作详情" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-input placeholder="请输入操作详情" v-model="queryParam.content"></a-input>
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24">
                <a-form-item label="创建时间" :labelCol="labelCol" :wrapperCol="wrapperCol">
                  <a-range-picker
                    style="width: 100%"
                    v-model="createTimeRange"
                    format="YYYY-MM-DD"
                    :placeholder="['开始时间', '结束时间']"
                    @change="onDateChange"
                    @ok="onDateOk"
                  />
                </a-form-item>
              </a-col>
              <a-col :md="6" :sm="24" >
                <span style="float: left;overflow: hidden;" class="table-page-search-submitButtons">
                  <a-button type="primary" @click="searchQuery">查询</a-button>
                  <a-button style="margin-left: 8px" @click="searchReset">重置</a-button>
                  <a @click="handleToggleSearch" style="margin-left: 8px">
                    {{ toggleSearchStatus ? '收起' : '展开' }}
                    <a-icon :type="toggleSearchStatus ? 'up' : 'down'"/>
                  </a>
                </span>
              </a-col>
              <template v-if="toggleSearchStatus">
                <a-col :md="6" :sm="24">
                  <a-form-item label="操作员" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input placeholder="请输入操作员账号或姓名" v-model="queryParam.userInfo"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item label="操作IP" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-input placeholder="请输入操作IP" v-model="queryParam.clientIp"></a-input>
                  </a-form-item>
                </a-col>
                <a-col :md="6" :sm="24">
                  <a-form-item label="操作状态" :labelCol="labelCol" :wrapperCol="wrapperCol">
                    <a-select v-model="queryParam.status" placeholder="请选择操作状态">
                      <a-select-option value="">请选择</a-select-option>
                      <a-select-option value="0">成功</a-select-option>
                      <a-select-option value="1">失败</a-select-option>
                    </a-select>
                  </a-form-item>
                </a-col>
              </template>
            </a-row>
          </a-form>
        </div>
        <!-- table区域-begin -->
        <a-table
          ref="table"
          bordered
          size="middle"
          rowKey="id"
          :columns="columns"
          :dataSource="dataSource"
          :pagination="ipagination"
          :scroll="scroll"
          :loading="loading"
          @change="handleTableChange">
          <span slot="content" slot-scope="text">
            <a v-if="text" @click="showContentDetail(text)" :title="text">
              {{ shortContent(text) }}
            </a>
            <span v-else>-</span>
          </span>
        </a-table>
        <a-modal
          title="操作详情"
          :visible="contentDetailVisible"
          :footer="null"
          :width="720"
          @cancel="contentDetailVisible = false">
          <pre style="white-space: pre-wrap; word-break: break-all; margin: 0; max-height: 60vh; overflow: auto;">{{ contentDetailText }}</pre>
        </a-modal>
        <!-- table区域-end -->
      </a-card>
    </a-col>
  </a-row>
</template>
<!-- f r o m 7 5  2 7 1  8 9 2 0 -->
<script>
  import { JeecgListMixin } from '@/mixins/JeecgListMixin'

  export default {
    name: "LogList",
    mixins:[JeecgListMixin],
    data () {
      return {
        // 查询条件（日期区间单独绑定，避免 search JSON 带 [] 被 Tomcat 400）
        createTimeRange: [],
        contentDetailVisible: false,
        contentDetailText: '',
        queryParam: {
          operation:'',
          content:'',
          userInfo: '',
          clientIp:'',
          status:''
        },
        tabKey: "1",
        // 表头
        columns: [
          {
            title: '#',
            dataIndex: '',
            key:'rowIndex',
            width:40,
            align:"center",
            customRender:function (t,r,index) {
              return parseInt(index)+1;
            }
          },
          {title: '操作模块', dataIndex: 'operation', width: 120, align: "left"},
          {title: '操作详情', dataIndex: 'content', scopedSlots: { customRender: 'content' }, width: 350, align:"left" },
          {title: '操作员账号', dataIndex: 'loginName', width: 80, align: "left"},
          {title: '操作员姓名', dataIndex: 'userName', width: 80, align: "left"},
          {
            title: '操作状态', dataIndex: 'status',width:80, align:"left",
            customRender:function (text) {
              if(text){
                return "失败";
              }else {
                return "成功";
              }
            }
          },
          {title: '操作IP', dataIndex: 'clientIp', width: 110, align: "left"},
          {title: '操作时间', dataIndex: 'createTimeStr', width: 120, align: "left"}
        ],
        operateColumn:
        {
          title: '操作类型',
          dataIndex: 'operateType_dictText',
          align:"center",
        },
        labelCol: {
          span: 5
        },
        wrapperCol: {
          span: 18,
          offset: 1
        },
        url: {
          list: "/log/list",
        }
      }
    },
    methods: {
      shortContent (text) {
        if (!text) {
          return ''
        }
        return text.length > 60 ? (text.substring(0, 60) + '...') : text
      },
      showContentDetail (text) {
        this.contentDetailText = text || ''
        this.contentDetailVisible = true
      },
      // 日志类型
      callback(key){
        // 动态添加操作类型列
        if (key == 2) {
          this.tabKey = '2';
          this.columns.splice(7, 0, this.operateColumn);
        }else if(this.columns.length == 9)
        {
          this.tabKey = '1';
          this.columns.splice(7,1);
        }

        let that=this;
        that.queryParam.logType=key;
        that.loadData();
      },
      onDateChange: function (value, dateString) {
        this.createTimeRange = value || []
        this.queryParam.beginTime=dateString[0];
        this.queryParam.endTime=dateString[1];
      },
      searchReset () {
        this.createTimeRange = []
        this.queryParam = {
          operation: '',
          content: '',
          userInfo: '',
          clientIp: '',
          status: ''
        }
        this.loadData(1)
      },
      onDateOk(value) {
        console.log(value);
      },
    }
  }
</script>
<style scoped>
  @import '~@assets/less/common.less'
</style>