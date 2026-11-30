<template xmlns="http://www.w3.org/1999/html">
  <j-modal
      :title="title"
      :width="width"
      :visible="visible"
      :maskClosable="false"
      :keyboard="false"
      :forceRender="true"
      :style="modalStyle"
      @cancel="handleCancel"
      wrapClassName="ant-modal-cust-warp">
    <template slot="footer">
      <a-button v-if="billPrintFlag" @click="handlePrint">三联打印预览</a-button>
      <!--此处为解决缓存问题-->
      <a-button v-if="billType === '零售出库'" v-print="'#retailOutPrint'">普通打印</a-button>
      <a-button v-if="billType === '零售退货入库'" v-print="'#retailBackPrint'">普通打印</a-button>
      <a-button v-if="billType === '采购订单'" v-print="'#purchaseOrderPrint'">普通打印</a-button>
      <a-button v-if="billType === '采购入库'" v-print="'#purchaseInPrint'">普通打印</a-button>
      <a-button v-if="billType === '采购退货出库'" v-print="'#purchaseBackPrint'">普通打印</a-button>
      <a-button v-if="billType === '销售订单'" v-print="'#saleOrderPrint'">普通打印</a-button>
      <a-button v-if="billType === '销售出库'" v-print="'#saleOutPrint'">普通打印</a-button>
      <a-button v-if="billType === '销售退货入库'" v-print="'#saleBackPrint'">普通打印</a-button>
      <a-button v-if="billType === '其它入库'" v-print="'#otherInPrint'">普通打印</a-button>
      <a-button v-if="billType === '其它出库'" v-print="'#otherOutPrint'">普通打印</a-button>
      <a-button v-if="billType === '调拨出库'" v-print="'#allocationOutPrint'">普通打印</a-button>
      <a-button v-if="billType === '组装单'" v-print="'#assemblePrint'">普通打印</a-button>
      <a-button v-if="billType === '拆卸单'" v-print="'#disassemblePrint'">普通打印</a-button>
      <a-button v-if="billType === '盘点复盘'" v-print="'#stockCheckReplayPrint'">普通打印</a-button>
      <!--导出Excel-->
      <a-button v-if="billType === '零售出库'||billType === '零售退货入库'" @click="retailExportExcel()">导出</a-button>
      <a-button v-if="billType === '采购订单'||billType === '销售订单'" @click="orderExportExcel()">导出</a-button>
      <a-button v-if="billType === '采购入库'||billType === '采购退货出库'||billType === '销售出库'||billType === '销售退货入库'"
                @click="purchaseSaleExportExcel()">导出</a-button>
      <a-button v-if="billType === '其它入库'||billType === '其它出库'" @click="otherExportExcel()">导出</a-button>
      <a-button v-if="billType === '调拨出库'" @click="allocationOutExportExcel()">导出</a-button>
      <a-button v-if="billType === '组装单'||billType === '拆卸单'" @click="assembleExportExcel()">导出</a-button>
      <a-button v-if="billType === '盘点复盘'" @click="stockCheckReplayExportExcel()">导出</a-button>
      <!--反审核-->
      <a-button v-if="checkFlag && isCanBackCheck && model.status==='1'" @click="handleBackCheck()">反审核</a-button>
      <a-button key="back" @click="handleCancel">取消</a-button>
    </template>
    <a-form :form="form">
      <!--零售出库-->
      <template v-if="billType === '零售出库'">
        <section ref="print" id="retailOutPrint">
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="会员卡号">
                <a-input v-decorator="['id']" hidden/>
                {{model.organName}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据日期">
                {{model.operTimeStr}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据编号">
                {{model.number}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="收款类型">
                {{model.payType}}
              </a-form-item>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="18" :md="12" :sm="24">
              <div :style="tableWidthRetail">
                <a-table
                    ref="table"
                    size="middle"
                    bordered
                    rowKey="id"
                    :pagination="false"
                    :columns="columns"
                    :dataSource="dataSource">
                </a-table>
              </div>
            </a-col>
            <a-col :span="6">
              <a-row class="form-row" :gutter="24">
                <a-col :lg="24" :md="6" :sm="6">
                  <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据金额">
                    {{model.changeAmount}}
                  </a-form-item>
                </a-col>
                <a-col :lg="24" :md="6" :sm="6">
                  <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="收款金额">
                    {{model.getAmount}}
                  </a-form-item>
                </a-col>
                <a-col :lg="24" :md="6" :sm="6">
                  <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="找零">
                    {{model.backAmount}}
                  </a-form-item>
                </a-col>
                <a-col :lg="24" :md="6" :sm="6">
                  <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="收款账户">
                    {{model.accountName}}
                  </a-form-item>
                </a-col>
                <a-col v-if="model.hasBackFlag" :lg="24" :md="6" :sm="6">
                  <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="退货单号">
                    <template v-for="(item, index) in linkNumberList">
                      <a @click="myHandleDetail(item.number)">{{item.number}}</a><br/>
                    </template>
                  </a-form-item>
                </a-col>
              </a-row>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="24" :md="24" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">
                {{model.remark}}
              </a-form-item>
            </a-col>
          </a-row>
        </section>
      </template>
      <!--零售退货-->
      <template v-else-if="billType === '零售退货入库'">
        <section ref="print" id="retailBackPrint">
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="会员卡号">
                <a-input v-decorator="['id']" hidden/>
                {{model.organName}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据日期">
                {{model.operTimeStr}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据编号">
                {{model.number}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="关联单据">
                <a @click="myHandleDetail(model.linkNumber)">{{model.linkNumber}}</a>
              </a-form-item>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="18" :md="12" :sm="24">
              <div :style="tableWidthRetail">
                <a-table
                    ref="table"
                    size="middle"
                    bordered
                    rowKey="id"
                    :pagination="false"
                    :columns="columns"
                    :dataSource="dataSource">
                </a-table>
              </div>
            </a-col>
            <a-col :span="6">
              <a-row class="form-row" :gutter="24">
                <a-col :lg="24" :md="6" :sm="6">
                  <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据金额">
                    {{model.changeAmount}}
                  </a-form-item>
                </a-col>
                <a-col :lg="24" :md="6" :sm="6">
                  <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="付款金额">
                    {{model.getAmount}}
                  </a-form-item>
                </a-col>
                <a-col :lg="24" :md="6" :sm="6">
                  <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="找零">
                    {{model.backAmount}}
                  </a-form-item>
                </a-col>
                <a-col :lg="24" :md="6" :sm="6">
                  <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="付款账户">
                    {{model.accountName}}
                  </a-form-item>
                </a-col>
              </a-row>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="24" :md="24" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">
                {{model.remark}}
              </a-form-item>
            </a-col>
          </a-row>
        </section>
      </template>
      <!--采购订单-->
      <template v-else-if="billType === '采购订单'">
        <section ref="print" id="purchaseOrderPrint">
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="供应商">
                <a-input v-decorator="['id']" hidden/>
                {{model.organName}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据日期">
                {{model.operTimeStr}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据编号">
                {{model.number}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item v-if="purchaseBySaleFlag" :labelCol="labelCol" :wrapperCol="wrapperCol" label="关联订单">
                {{model.linkNumber}}
              </a-form-item>
            </a-col>
          </a-row>
          <div :style="tableWidth">
            <a-table
                ref="table"
                size="middle"
                bordered
                rowKey="id"
                :pagination="false"
                :columns="columns"
                :dataSource="dataSource">
            </a-table>
          </div>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="24" :md="24" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">
                {{model.remark}}
              </a-form-item>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="优惠率">
                {{model.discount}}%
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="付款优惠">
                {{model.discountMoney}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="{xs: { span: 24 },sm: { span: 6 }}" :wrapperCol="wrapperCol" label="优惠后金额">
                {{model.discountLastMoney}}
              </a-form-item>
            </a-col>
            <a-col :span="6"></a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="结算账户">
                {{model.accountName}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="支付订金">
                {{model.changeAmount}}
              </a-form-item>
            </a-col>
            <a-col :span="6"></a-col>
            <a-col :span="6"></a-col>
          </a-row>
        </section>
      </template>
      <!--采购入库-->
      <template v-else-if="billType === '采购入库'">
        <section ref="print" id="purchaseInPrint">
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="供应商">
                <a-input v-decorator="['id']" hidden/>
                {{model.organName}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据日期">
                {{model.operTimeStr}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据编号">
                {{model.number}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="关联订单">
                <a @click="myHandleDetail(model.linkNumber)">{{model.linkNumber}}</a>
              </a-form-item>
            </a-col>
          </a-row>
          <div :style="tableWidth">
            <a-table
                ref="table"
                size="middle"
                bordered
                rowKey="id"
                :pagination="false"
                :columns="columns"
                :dataSource="dataSource">
            </a-table>
          </div>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="24" :md="24" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">
                {{model.remark}}
              </a-form-item>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="优惠率">
                {{model.discount}}%
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="付款优惠">
                {{model.discountMoney}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="{xs: { span: 24 },sm: { span: 6 }}" :wrapperCol="wrapperCol" label="优惠后金额">
                {{model.discountLastMoney}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="其它费用">
                {{model.otherMoney}}
              </a-form-item>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="结算账户">
                {{model.accountName}}
              </a-form-item>
            </a-col>
            <a-col v-if="model.deposit" :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="扣除订金">
                {{model.deposit}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="本次付款">
                {{model.changeAmount}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="本次欠款">
                {{model.debt}}
              </a-form-item>
            </a-col>
            <a-col v-if="model.hasBackFlag" :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="退货单号">
                <template v-for="(item, index) in linkNumberList">
                  <a @click="myHandleDetail(item.number)">{{item.number}}</a><br/>
                </template>
              </a-form-item>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col v-if="financialBillNoList.length" :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="付款单号">
                <template v-for="(item, index) in financialBillNoList">
                  <a @click="myHandleFinancialDetail(item.billNo)">{{item.billNo}}</a><br/>
                </template>
              </a-form-item>
            </a-col>
          </a-row>
        </section>
      </template>
      <!--采购退货-->
      <template v-else-if="billType === '采购退货出库'">
        <section ref="print" id="purchaseBackPrint">
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="供应商">
                <a-input v-decorator="['id']" hidden/>
                {{model.organName}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据日期">
                {{model.operTimeStr}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据编号">
                {{model.number}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="关联单据">
                <a @click="myHandleDetail(model.linkNumber)">{{model.linkNumber}}</a>
              </a-form-item>
            </a-col>
          </a-row>
          <div :style="tableWidth">
            <a-table
                ref="table"
                size="middle"
                bordered
                rowKey="id"
                :pagination="false"
                :columns="columns"
                :dataSource="dataSource">
            </a-table>
          </div>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="24" :md="24" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">
                {{model.remark}}
              </a-form-item>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="优惠率">
                {{model.discount}}%
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="退款优惠">
                {{model.discountMoney}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="{xs: { span: 24 },sm: { span: 6 }}" :wrapperCol="wrapperCol" label="优惠后金额">
                {{model.discountLastMoney}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="其它费用">
                {{model.otherMoney}}
              </a-form-item>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="结算账户">
                {{model.accountName}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="本次退款">
                {{model.changeAmount}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="本次欠款">
                {{model.debt}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
            </a-col>
          </a-row>
        </section>
      </template>
      <!--销售订单-->
      <template v-else-if="billType === '销售订单'">
        <section ref="print" id="saleOrderPrint">
          <a-row :gutter="24" style="border-top: 0.4px solid grey;">
            <!--            <a-col :span="6">-->
            <!--              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="客户">-->
            <!--                <a-input v-decorator="['id']" hidden/>-->
            <!--                {{model.organName}}-->
            <!--              </a-form-item>-->
            <!--            </a-col>-->
            <a-col :span="4" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">&nbsp;订单编号：&nbsp;<span style="font-weight: bolder;color: red;">{{model.number}}</span></div>
<!--              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="订单编号">{{model.number}}</a-form-item>-->
            </a-col>
            <a-col :span="4" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">业务员：&nbsp;{{model.salesMan}}</div>
            </a-col>
            <a-col :span="5" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">客户名称：&nbsp;<span style="font-weight: bolder;color: red;">{{model.customer}}</span></div>
<!--              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="客户名称">-->
<!--                {{model.customer}}-->
<!--              </a-form-item>-->
            </a-col>
            <a-col :span="5" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;font-weight: bolder;color: red;">货源：&nbsp;<a-checkbox style="color: red;">现货</a-checkbox><a-checkbox style="color: red;">定制</a-checkbox></div>
<!--              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="货源">-->
<!--                <a-checkbox> 现货 </a-checkbox>-->
<!--                <a-checkbox> 定制 </a-checkbox>-->
<!--              </a-form-item>-->
            </a-col>
            <a-col :span="6" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">下单日期：&nbsp;{{model.operTimeStr}}</div>
<!--              <a-form-item :labelCol="labelCol"  :wrapperCol="wrapperCol" label="下单日期">-->
<!--                {{model.operTimeStr}}-->
<!--              </a-form-item>-->
            </a-col>
            <a-col :span="6" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;font-weight: bolder;color: red;">&nbsp;交货日期：&nbsp;</div>
              <!--              <a-form-item :labelCol="labelCol"  :wrapperCol="wrapperCol" label="交货日期">-->

              <!--              </a-form-item>-->
            </a-col>
            <a-col :span="6" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">销售单价：<span style="font-weight: bolder;color: red;"></span></div>
<!--              <a-form-item :labelCol="labelCol"  :wrapperCol="wrapperCol" label="业务员">-->
<!--                {{model.salesManStr}}-->
<!--              </a-form-item>-->
            </a-col>

            <a-col :span="6" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">定金：&nbsp;{{model.financialDeposit}}</div>

<!--              <a-form-item :labelCol="labelCol"  :wrapperCol="wrapperCol" label="定金">-->
<!--                {{model.financialDeposit}}-->
<!--              </a-form-item>-->
            </a-col>
            <a-col :span="6" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">应收尾款：&nbsp;{{model.financialBalance}}</div>
<!--              <a-form-item :labelCol="labelCol"  :wrapperCol="wrapperCol" label="应收尾款">-->
<!--                {{model.financialBalance}}-->
<!--              </a-form-item>-->
            </a-col>
          </a-row>
            <a-row :gutter="24" style="">
              <a-col :span="12" style="border: 0.2px solid grey">
                <div style="height: 30px;line-height: 30px;">&nbsp;款式：&nbsp;<span style="font-weight: bolder;color: red;">{{model.commodityNoStr}}</span></div>
                <!--              <a-form-item :labelCol="labelCol"  :wrapperCol="wrapperCol" label="应收尾款">-->
                <!--                {{model.financialBalance}}-->
                <!--              </a-form-item>-->
              </a-col>
              <a-col :span="12" style="border: 0.2px solid grey">
                <div style="height: 30px;line-height: 30px;">颜色：&nbsp;<span style="font-weight: bolder;color: red;">{{model.color}}</span></div>
                <!--              <a-form-item :labelCol="labelCol"  :wrapperCol="wrapperCol" label="应收尾款">-->
                <!--                {{model.financialBalance}}-->
                <!--              </a-form-item>-->
              </a-col>
            </a-row>
          <a-row :gutter="24" style="">
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;">款式</div>-->
<!--            </a-col>-->
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">&nbsp;数量</div>
            </a-col>
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;">颜色</div>-->
<!--            </a-col>-->
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">S</div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">M</div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">L</div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">XL</div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="margin-left:0px;height: 30px;line-height: 30px;">2XL</div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">3XL</div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">4XL</div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">5XL</div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">6XL</div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">7XL</div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">XS</div>
            </a-col>
<!--            <a-col :span="5" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;">备注</div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border-left: 0.2px solid grey;border-right: 0.2px solid grey;border-top: 0.2px solid grey;">-->
<!--              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red;">{{model.commodityNoStr}}</span></div>-->
<!--            </a-col>-->
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red;">&nbsp;{{model.numbers}}</span></div>
            </a-col>
<!--            <a-col :span="1" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red;">{{model.color}}</span></div>-->
<!--            </a-col>-->
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red;white-space:nowrap;">{{model.size1}}</span></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red;white-space:nowrap;">{{model.size2}}</span></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red;white-space:nowrap;">{{model.size3}}</span></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red;white-space:nowrap;">{{model.size4}}</span></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height:30px;"><span style="font-weight: bolder;color: red;white-space:nowrap;">{{model.size5}}</span></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red;white-space:nowrap;">{{model.size6}}</span></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red;white-space:nowrap;">{{model.size7}}</span></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red;white-space:nowrap;">{{model.size8}}</span></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red;white-space:nowrap;">{{model.size9}}</span></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red;white-space:nowrap;">{{model.size10}}</span></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red;white-space:nowrap;">{{model.size11}}</span></div>
            </a-col>
<!--            <a-col :span="5" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"><span style="font-weight: bolder;color: red">{{model.orderRemark}}</span></div>-->
<!--            </a-col>-->

<!--            <a-col :span="2" style="border-left: 0.2px solid grey;border-right: 0.2px solid grey;">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"></div>
            </a-col>
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"></div>
            </a-col>
            <a-col :span="2" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;"></div>
            </a-col>
<!--            <a-col :span="5" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->

<!--            <a-col :span="2" style="border-left: 0.2px solid grey;border-right: 0.2px solid grey;border-bottom: 0.2px solid grey;">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="2" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->
<!--            <a-col :span="5" style="border: 0.2px solid grey">-->
<!--              <div style="height: 30px;line-height: 30px;"></div>-->
<!--            </a-col>-->

            <a-col :span="6" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">&nbsp;是否开票：&nbsp;{{model.billingRate}}</div>
            </a-col>
            <a-col v-if="saleOrderDetailScene === 'finance'" :span="6" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">&nbsp;付款日期：&nbsp;<span style="font-weight: bolder;color: red;">{{model.paymentDate}}</span></div>
            </a-col>
            <a-col v-if="saleOrderDetailScene === 'finance'" :span="6" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">付款公司：<span style="font-weight: bolder;color: red;">{{model.paymentCompany}}</span></div>
            </a-col>
            <a-col :span="6" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">收货人姓名：<span style="font-weight: bolder;color: red;"></span></div>
            </a-col>
            <a-col :span="6" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">联系电话：<span style="font-weight: bolder;color: red;"></span></div>
            </a-col>
            <a-col :span="6" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">运费付款方：<span style="font-weight: bolder;color: red;">{{model.freightPayer}}</span></div>
            </a-col>
            <a-col :span="10" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">&nbsp;客户地址：<span style="font-weight: bolder;color: red;"></span></div>
            </a-col>
            <a-col :span="4" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;">实发数量：&nbsp;</div>
            </a-col>
            <a-col :span="10" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;font-weight: bolder;color: red;">特别提醒：&nbsp;
                <a-checkbox style="color: red;"> 等通知放货 </a-checkbox>
                <a-checkbox style="color: red;"> 直接送货上门 </a-checkbox>
                <a-checkbox style="color: red;"> 物流站自提 </a-checkbox></div>
            </a-col>
            <a-col :span="6" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;font-weight: bolder;color: red;">&nbsp;发货日期：&nbsp;</div>
            </a-col>
            <a-col :span="18" style="border: 0.2px solid grey">
              <div style="height: 30px;line-height: 30px;font-weight: bolder;color: red;">备注：<span style="font-weight: bolder;color: red">{{model.orderRemark}}</span></div>
            </a-col>

          </a-row>
<!--          <br>-->
          <div :style="tableWidth" v-show="false">
            <a-table
                style="border: 0.2px solid grey"
                ref="table"
                size="middle"
                bordered
                rowKey="id"
                :pagination="false"
                :columns="columns"
                :dataSource="dataSource">
            </a-table>
          </div>
<!--          <br>-->
          <a-row class="form-row" :gutter="24" style="border: 0.2px solid grey">
            <template v-for="(file,index) in saleFileList">
                <a-col :span="5">
                  <br>
<!--                  <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="前胸图">-->
                    <img :src="getImgUrl(fileList,index)" style="height:300px;max-width:225px;"/>
<!--                  </a-form-item>-->
                </a-col>
<!--                <a-col :span="6">-->
<!--                  <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="后背图">-->
<!--                    <img :src="getImgUrl(fileList,1)" style="height:300px;max-width:225px;"/>-->
<!--                  </a-form-item>-->
<!--                </a-col>-->
            </template>
            <template v-if="fileList && fileList.length>0">
              <a-col :span="4" style="float:right">
                <br>
                <div>前胸：_______________</div>
                <br>
                <div>后背：_______________</div>
                <br>
                <div>袖子：_______________</div>
              </a-col>
            </template>
<!--            <template v-if="fileList && fileList.length>0">-->
<!--              <a-col :lg="6" :span="6">-->
<!--                  <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="前胸图">-->
<!--                    <img :src="getImgUrl(fileList,0)" style="height:300px;max-width:225px;"/>-->
<!--                  </a-form-item>-->
<!--                </a-col>-->
<!--              <a-col :span="6">-->
<!--                <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="后背图">-->
<!--                  <img :src="getImgUrl(fileList,1)" style="height:300px;max-width:225px;"/>-->
<!--                </a-form-item>-->
<!--              </a-col>-->
<!--              <a-col :span="14"></a-col>-->
<!--            </template>-->
          </a-row>

<!--          <a-row class="form-row" :gutter="24">-->
<!--            <a-col :lg="6" :md="12" :sm="24">-->
<!--              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">-->
<!--                备注：-->
<!--              </a-form-item>-->
<!--            </a-col>-->
<!--          </a-row>-->
<!--          <a-row class="form-row" :gutter="48">-->
<!--            <a-col :lg="6" :md="12" :sm="24">-->
<!--              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="下单备注：" style="padding:20px 10px;">{{model.orderRemark}}</a-form-item>-->
<!--            </a-col>-->
<!--          </a-row>-->
          <a-row class="form-row" :gutter="24">
            <a-col :lg="6" :span="6">
              <a-form-item :labelCol="{xs: { span: 24 },sm: { span: 10 }}" :wrapperCol="wrapperCol" label="开单人(签名)：">
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="{xs: { span: 24 },sm: { span: 10 }}" :wrapperCol="wrapperCol" label="出库人(签名)：">
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="{xs: { span: 24 },sm: { span: 10 }}" :wrapperCol="wrapperCol" label="印刷人确认(签名)：">
              </a-form-item>
            </a-col>
            <a-col :span="6"></a-col>
          </a-row>
<!--          <a-row class="form-row" :gutter="24">-->
<!--            <a-col :span="6">-->
<!--              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="结算账户">-->
<!--                {{model.accountName}}-->
<!--              </a-form-item>-->
<!--            </a-col>-->
<!--            <a-col :span="6">-->
<!--              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="收取订金">-->
<!--                {{model.changeAmount}}-->
<!--              </a-form-item>-->
<!--            </a-col>-->
<!--            <a-col :span="6"></a-col>-->
<!--            <a-col :span="6"></a-col>-->
<!--          </a-row>-->
        </section>
      </template>
      <!--销售出库-->
      <template v-else-if="billType === '销售出库'">
        <section ref="print" id="saleOutPrint">
          <a-row class="form-row" :gutter="24">
            <!--            <a-col :span="6">-->
            <!--              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="客户">-->
            <!--                <a-input v-decorator="['id']" hidden/>-->
            <!--                {{model.organName}}-->
            <!--              </a-form-item>-->
            <!--            </a-col>-->
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="客户名称">
                {{model.customer}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据日期">
                {{model.operTimeStr}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据编号">
                {{model.number}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="关联订单">
                <a @click="myHandleDetail(model.linkNumber)">{{model.linkNumber}}</a>
              </a-form-item>
            </a-col>
          </a-row>
          <div :style="tableWidth">
            <a-table
                ref="table"
                size="middle"
                bordered
                rowKey="id"
                :pagination="false"
                :columns="columns"
                :dataSource="dataSource">
            </a-table>
          </div>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="24" :md="24" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">
                {{model.remark}}
              </a-form-item>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="优惠率">
                {{model.discount}}%
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="收款优惠">
                {{model.discountMoney}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="{xs: { span: 24 },sm: { span: 6 }}" :wrapperCol="wrapperCol" label="优惠后金额">
                {{model.discountLastMoney}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="其它费用">
                {{model.otherMoney}}
              </a-form-item>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="结算账户">
                {{model.accountName}}
              </a-form-item>
            </a-col>
            <a-col v-if="model.deposit" :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="扣除订金">
                {{model.deposit}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="本次收款">
                {{model.changeAmount}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="本次欠款">
                {{model.debt}}
              </a-form-item>
            </a-col>
            <a-col v-if="model.hasBackFlag" :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="退货单号">
                <template v-for="(item, index) in linkNumberList">
                  <a @click="myHandleDetail(item.number)">{{item.number}}</a><br/>
                </template>
              </a-form-item>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="销售人员">
                {{model.salesManStr}}
              </a-form-item>
            </a-col>
            <a-col v-if="financialBillNoList.length" :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="收款单号">
                <template v-for="(item, index) in financialBillNoList">
                  <a @click="myHandleFinancialDetail(item.billNo)">{{item.billNo}}</a><br/>
                </template>
              </a-form-item>
            </a-col>
          </a-row>
        </section>
      </template>
      <!--销售退货-->
      <template v-else-if="billType === '销售退货入库'">
        <section ref="print" id="saleBackPrint">
          <a-row class="form-row" :gutter="24">
            <!--            <a-col :span="6">-->
            <!--              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="客户">-->
            <!--                <a-input v-decorator="['id']" hidden/>-->
            <!--                {{model.organName}}-->
            <!--              </a-form-item>-->
            <!--            </a-col>-->
            <a-col :span="8">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据日期">
                {{model.operTimeStr}}
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据编号">
                {{model.number}}
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="关联单据">
                <a @click="myHandleDetail(model.linkNumber)">{{model.linkNumber}}</a>
              </a-form-item>
            </a-col>
          </a-row>
          <div :style="tableWidth">
            <a-table
                ref="table"
                size="middle"
                bordered
                rowKey="id"
                :pagination="false"
                :columns="columns"
                :dataSource="dataSource">
            </a-table>
          </div>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="24" :md="24" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">
                {{model.remark}}
              </a-form-item>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="优惠率">
                {{model.discount}}%
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="退款优惠">
                {{model.discountMoney}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="{xs: { span: 24 },sm: { span: 6 }}" :wrapperCol="wrapperCol" label="优惠后金额">
                {{model.discountLastMoney}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="其它费用">
                {{model.otherMoney}}
              </a-form-item>
            </a-col>
          </a-row>
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="结算账户">
                {{model.accountName}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="本次退款">
                {{model.changeAmount}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="本次欠款">
                {{model.debt}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="销售人员">
                {{model.salesManStr}}
              </a-form-item>
            </a-col>
          </a-row>
        </section>
      </template>
      <!--其它入库-->
      <template v-else-if="billType === '其它入库'">
        <section ref="print" id="otherInPrint">
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="供应商">
                <a-input v-decorator="['id']" hidden/>
                {{model.organName}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据日期">
                {{model.operTimeStr}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据编号">
                {{model.number}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="关联单据">
                {{model.linkNumber}} {{model.billType}}
              </a-form-item>
            </a-col>
          </a-row>
          <div :style="tableWidth">
            <a-table
                ref="table"
                size="middle"
                bordered
                rowKey="id"
                :pagination="false"
                :columns="columns"
                :dataSource="dataSource">
            </a-table>
          </div>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="24" :md="24" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">
                {{model.remark}}
              </a-form-item>
            </a-col>
          </a-row>
        </section>
      </template>
      <!--其它出库-->
      <template v-else-if="billType === '其它出库'">
        <section ref="print" id="otherOutPrint">
          <a-row class="form-row" :gutter="24">
            <!--            <a-col :span="6">-->
            <!--              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="客户">-->
            <!--                <a-input v-decorator="['id']" hidden/>-->
            <!--                {{model.organName}}-->
            <!--              </a-form-item>-->
            <!--            </a-col>-->
            <a-col :span="8">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据日期">
                {{model.operTimeStr}}
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据编号">
                {{model.number}}
              </a-form-item>
            </a-col>
            <a-col :span="8">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="关联单据">
                {{model.linkNumber}} {{model.billType}}
              </a-form-item>
            </a-col>
          </a-row>
          <div :style="tableWidth">
            <a-table
                ref="table"
                size="middle"
                bordered
                rowKey="id"
                :pagination="false"
                :columns="columns"
                :dataSource="dataSource">
            </a-table>
          </div>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="24" :md="24" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">
                {{model.remark}}
              </a-form-item>
            </a-col>
          </a-row>
        </section>
      </template>
      <!--调拨出库-->
      <template v-else-if="billType === '调拨出库'">
        <section ref="print" id="allocationOutPrint">
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据日期">
                {{model.operTimeStr}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据编号">
                {{model.number}}
              </a-form-item>
            </a-col>
            <a-col :span="6"></a-col>
            <a-col :span="6"></a-col>
          </a-row>
          <div :style="tableWidth">
            <a-table
                ref="table"
                size="middle"
                bordered
                rowKey="id"
                :pagination="false"
                :columns="columns"
                :dataSource="dataSource">
            </a-table>
          </div>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="24" :md="24" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">
                {{model.remark}}
              </a-form-item>
            </a-col>
          </a-row>
        </section>
      </template>
      <!--组装单-->
      <template v-else-if="billType === '组装单'">
        <section ref="print" id="assemblePrint">
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据日期">
                {{model.operTimeStr}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据编号">
                {{model.number}}
              </a-form-item>
            </a-col>
            <a-col :span="6"></a-col>
            <a-col :span="6"></a-col>
          </a-row>
          <div :style="tableWidth">
            <a-table
                ref="table"
                size="middle"
                bordered
                rowKey="id"
                :pagination="false"
                :columns="columns"
                :dataSource="dataSource">
            </a-table>
          </div>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="24" :md="24" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">
                {{model.remark}}
              </a-form-item>
            </a-col>
          </a-row>
        </section>
      </template>
      <!--拆卸单-->
      <template v-else-if="billType === '拆卸单'">
        <section ref="print" id="disassemblePrint">
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据日期">
                {{model.operTimeStr}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据编号">
                {{model.number}}
              </a-form-item>
            </a-col>
            <a-col :span="6"></a-col>
            <a-col :span="6"></a-col>
          </a-row>
          <div :style="tableWidth">
            <a-table
                ref="table"
                size="middle"
                bordered
                rowKey="id"
                :pagination="false"
                :columns="columns"
                :dataSource="dataSource">
            </a-table>
          </div>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="24" :md="24" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">
                {{model.remark}}
              </a-form-item>
            </a-col>
          </a-row>
        </section>
      </template>
      <!--盘点复盘-->
      <template v-else-if="billType === '盘点复盘'">
        <section ref="print" id="stockCheckReplayPrint">
          <a-row class="form-row" :gutter="24">
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据日期">
                {{model.operTimeStr}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="单据编号">
                {{model.number}}
              </a-form-item>
            </a-col>
            <a-col :span="6">
              <a-form-item :labelCol="labelCol" :wrapperCol="wrapperCol" label="关联单据">
                {{model.linkNumber}}
              </a-form-item>
            </a-col>
            <a-col :span="6"></a-col>
          </a-row>
          <div :style="tableWidth">
            <a-table
                ref="table"
                size="middle"
                bordered
                rowKey="id"
                :pagination="false"
                :columns="columns"
                :dataSource="dataSource">
            </a-table>
          </div>
          <a-row class="form-row" :gutter="24">
            <a-col :lg="24" :md="24" :sm="24">
              <a-form-item :labelCol="labelCol" :wrapperCol="{xs: { span: 24 },sm: { span: 24 }}" label="" style="padding:20px 10px;">
                {{model.remark}}
              </a-form-item>
            </a-col>
          </a-row>
        </section>
      </template>
<!--      <template v-if="fileList && fileList.length>0">-->
<!--        <a-row class="form-row" :gutter="24">-->
<!--          <a-col :span="10">-->
<!--            <a-form-item :labelCol="{xs: { span: 24 },sm: { span: 3 }}" :wrapperCol="{xs: { span: 24 },sm: { span: 21 }}" label="附件">-->
<!--              <j-upload v-model="fileList" bizPath="bill" :disabled="true" :buttonVisible="false"></j-upload>-->
<!--            </a-form-item>-->
<!--          </a-col>-->
<!--          <a-col :span="14"></a-col>-->
<!--        </a-row>-->
<!--      </template>-->
    </a-form>
    <bill-print-iframe ref="modalDetail"></bill-print-iframe>
    <financial-detail ref="financialDetailModal"></financial-detail>
  </j-modal>
</template>

<script>
import pick from 'lodash.pick'
import { getAction, postAction ,getFileAccessHttpUrl} from '@/api/manage'
import { findBillDetailByNumber, findFinancialDetailByNumber, getPlatformConfigByKey, getCurrentSystemConfig} from '@/api/api'
import { getMpListShort, getCheckFlag, openDownloadDialog, sheet2blob } from "@/utils/util"
import BillPrintIframe from './BillPrintIframe'
import FinancialDetail from '../../financial/dialog/FinancialDetail'
import JUpload from '@/components/jeecg/JUpload'
import Vue from 'vue'
import moment from "moment";
export default {
  name: 'BillDetail',
  components: {
    BillPrintIframe,
    FinancialDetail,
    JUpload
  },
  data () {
    return {
      title: "详情",
      width: '1600px',
      visible: false,
      modalStyle: '',
      model: {},
      isCanBackCheck: true,
      billType: '',
      saleOrderDetailScene: '',
      billPrintFlag: false,
      fileList: [],
      saleFileList: [],
      purchaseBySaleFlag: false,
      linkNumberList: [],
      financialBillNoList: [],
      /* 原始反审核是否开启 */
      checkFlag: true,
      tableWidth: {
        'width': '1500px'
      },
      tableWidthRetail: {
        'width': '1150px'
      },
      labelCol: {
        xs: { span: 24 },
        sm: { span: 5 },
      },
      wrapperCol: {
        xs: { span: 24 },
        sm: { span: 16 },
      },
      form: this.$form.createForm(this),
      loading: false,
      dataSource: [],
      url: {
        detailList: '/depotItem/getDetailList',
        detailList1: '/depotItem/getDetailList1',
        batchSetStatusUrl: "/depotHead/batchSetStatus"
      },
      //表头
      columns:[],
      //列定义
      defColumns: [],
      retailOutColumns: [
        { title: '仓库名称', dataIndex: 'depotName'},
        { title: '条码', dataIndex: 'barCode'},
        { title: '名称', dataIndex: 'name'},
        { title: '规格', dataIndex: 'standard'},
        { title: '型号', dataIndex: 'model'},
        { title: '颜色', dataIndex: 'color'},
        { title: '扩展信息', dataIndex: 'materialOther'},
        { title: '库存', dataIndex: 'stock'},
        { title: '单位', dataIndex: 'unit'},
        { title: '序列号', dataIndex: 'snList'},
        { title: '批号', dataIndex: 'batchNumber'},
        { title: '有效期', dataIndex: 'expirationDate'},
        { title: '多属性', dataIndex: 'sku'},
        { title: '数量', dataIndex: 'operNumber'},
        { title: '单价', dataIndex: 'unitPrice'},
        { title: '金额', dataIndex: 'allPrice'},
        { title: '重量', dataIndex: 'weight'},
        { title: '备注', dataIndex: 'remark'}
      ],
      retailBackColumns: [
        { title: '仓库名称', dataIndex: 'depotName'},
        { title: '条码', dataIndex: 'barCode'},
        { title: '名称', dataIndex: 'name'},
        { title: '规格', dataIndex: 'standard'},
        { title: '型号', dataIndex: 'model'},
        { title: '颜色', dataIndex: 'color'},
        { title: '扩展信息', dataIndex: 'materialOther'},
        { title: '库存', dataIndex: 'stock'},
        { title: '单位', dataIndex: 'unit'},
        { title: '序列号', dataIndex: 'snList'},
        { title: '批号', dataIndex: 'batchNumber'},
        { title: '有效期', dataIndex: 'expirationDate'},
        { title: '多属性', dataIndex: 'sku'},
        { title: '数量', dataIndex: 'operNumber'},
        { title: '单价', dataIndex: 'unitPrice'},
        { title: '金额', dataIndex: 'allPrice'},
        { title: '重量', dataIndex: 'weight'},
        { title: '备注', dataIndex: 'remark'}
      ],
      purchaseOrderColumns: [
        { title: '条码', dataIndex: 'barCode'},
        { title: '名称', dataIndex: 'name'},
        { title: '规格', dataIndex: 'standard'},
        { title: '型号', dataIndex: 'model'},
        { title: '颜色', dataIndex: 'color'},
        { title: '扩展信息', dataIndex: 'materialOther'},
        { title: '库存', dataIndex: 'stock'},
        { title: '单位', dataIndex: 'unit'},
        { title: '多属性', dataIndex: 'sku'},
        { title: '数量', dataIndex: 'operNumber'},
        { title: '已入库', dataIndex: 'finishNumber'},
        { title: '单价', dataIndex: 'unitPrice'},
        { title: '金额', dataIndex: 'allPrice'},
        { title: '税率(%)', dataIndex: 'taxRate'},
        { title: '税额', dataIndex: 'taxMoney'},
        { title: '价税合计', dataIndex: 'taxLastMoney'},
        { title: '备注', dataIndex: 'remark'}
      ],
      purchaseInColumns: [
        { title: '仓库名称', dataIndex: 'depotName'},
        { title: '条码', dataIndex: 'barCode'},
        { title: '名称', dataIndex: 'name'},
        { title: '规格', dataIndex: 'standard'},
        { title: '型号', dataIndex: 'model'},
        { title: '颜色', dataIndex: 'color'},
        { title: '扩展信息', dataIndex: 'materialOther'},
        { title: '库存', dataIndex: 'stock'},
        { title: '单位', dataIndex: 'unit'},
        { title: '序列号', dataIndex: 'snList'},
        { title: '批号', dataIndex: 'batchNumber'},
        { title: '有效期', dataIndex: 'expirationDate'},
        { title: '多属性', dataIndex: 'sku'},
        { title: '数量', dataIndex: 'operNumber'},
        { title: '单价', dataIndex: 'unitPrice'},
        { title: '金额', dataIndex: 'allPrice'},
        { title: '税率(%)', dataIndex: 'taxRate'},
        { title: '税额', dataIndex: 'taxMoney'},
        { title: '价税合计', dataIndex: 'taxLastMoney'},
        { title: '重量', dataIndex: 'weight'},
        { title: '备注', dataIndex: 'remark'}
      ],
      purchaseBackColumns: [
        { title: '仓库名称', dataIndex: 'depotName'},
        { title: '条码', dataIndex: 'barCode'},
        { title: '名称', dataIndex: 'name'},
        { title: '规格', dataIndex: 'standard'},
        { title: '型号', dataIndex: 'model'},
        { title: '颜色', dataIndex: 'color'},
        { title: '扩展信息', dataIndex: 'materialOther'},
        { title: '库存', dataIndex: 'stock'},
        { title: '单位', dataIndex: 'unit'},
        { title: '序列号', dataIndex: 'snList'},
        { title: '批号', dataIndex: 'batchNumber'},
        { title: '有效期', dataIndex: 'expirationDate'},
        { title: '多属性', dataIndex: 'sku'},
        { title: '数量', dataIndex: 'operNumber'},
        { title: '单价', dataIndex: 'unitPrice'},
        { title: '金额', dataIndex: 'allPrice'},
        { title: '税率(%)', dataIndex: 'taxRate'},
        { title: '税额', dataIndex: 'taxMoney'},
        { title: '价税合计', dataIndex: 'taxLastMoney'},
        { title: '重量', dataIndex: 'weight'},
        { title: '备注', dataIndex: 'remark'}
      ],
      saleOrderColumns: [
        { title: '货品编码', dataIndex: 'commodityNoStr', width: 150},
        // { title: '货品编码11', dataIndex: 'commodityNoStr',
        //   customRender:function (text,record,index) {
        //   console.log("text:"+text)
        //     console.log(record)
        //     text = record.commodityNo?text+"("+record.commodityName+")":text
        //     return text
        //   }},
        // { title: '货品名称', dataIndex: 'commodityName'},
        { title: '颜色', dataIndex: 'color'},
        { title: 'S', dataIndex: 'size1'},
        { title: 'M', dataIndex: 'size2'},
        { title: 'L', dataIndex: 'size3'},
        { title: 'XL', dataIndex: 'size4'},
        { title: '2XL', dataIndex: 'size5'},
        { title: '3XL', dataIndex: 'size6'},
        { title: '4XL', dataIndex: 'size7'},
        { title: '5XL', dataIndex: 'size8'},
        { title: '6XL', dataIndex: 'size9'},
        { title: '7XL', dataIndex: 'size10'},
        { title: 'XS', dataIndex: 'size11'},
        { title: '数量', dataIndex: 'numbers'},
        { title: '单价', dataIndex: 'financialUnitPrice'},
        { title: '金额', dataIndex: 'totalFinancialPrice'},
        { title: '下单备注', dataIndex: 'orderRemark'},
        // { title: '条码', dataIndex: 'barCode'},
        // { title: '名称', dataIndex: 'name'},
        // { title: '规格', dataIndex: 'standard'},
        // { title: '型号', dataIndex: 'model'},
        // { title: '颜色', dataIndex: 'color'},
        // { title: '扩展信息', dataIndex: 'materialOther'},
        // { title: '库存', dataIndex: 'stock'},
        // { title: '单位', dataIndex: 'unit'},
        // { title: '多属性', dataIndex: 'sku'},
        // { title: '数量', dataIndex: 'operNumber'},
        // { title: '已出库', dataIndex: 'finishNumber'},
        // { title: '单价', dataIndex: 'unitPrice'},
        // { title: '金额', dataIndex: 'allPrice'},
        // { title: '税率(%)', dataIndex: 'taxRate'},
        // { title: '税额', dataIndex: 'taxMoney'},
        // { title: '价税合计', dataIndex: 'taxLastMoney'},
        // { title: '备注', dataIndex: 'remark'}
      ],
      saleOutColumns: [
        { title: '仓库名称', dataIndex: 'depotName'},
        { title: '条码', dataIndex: 'barCode'},
        { title: '名称', dataIndex: 'name'},
        { title: '规格', dataIndex: 'standard'},
        { title: '型号', dataIndex: 'model'},
        { title: '颜色', dataIndex: 'color'},
        { title: '扩展信息', dataIndex: 'materialOther'},
        { title: '库存', dataIndex: 'stock'},
        { title: '单位', dataIndex: 'unit'},
        { title: '序列号', dataIndex: 'snList'},
        { title: '批号', dataIndex: 'batchNumber'},
        { title: '有效期', dataIndex: 'expirationDate'},
        { title: '多属性', dataIndex: 'sku'},
        { title: '数量', dataIndex: 'operNumber'},
        { title: '单价', dataIndex: 'unitPrice'},
        { title: '金额', dataIndex: 'allPrice'},
        { title: '税率(%)', dataIndex: 'taxRate'},
        { title: '税额', dataIndex: 'taxMoney'},
        { title: '价税合计', dataIndex: 'taxLastMoney'},
        { title: '重量', dataIndex: 'weight'},
        { title: '备注', dataIndex: 'remark'}
      ],
      saleBackColumns: [
        { title: '仓库名称', dataIndex: 'depotName'},
        { title: '条码', dataIndex: 'barCode'},
        { title: '名称', dataIndex: 'name'},
        { title: '规格', dataIndex: 'standard'},
        { title: '型号', dataIndex: 'model'},
        { title: '颜色', dataIndex: 'color'},
        { title: '扩展信息', dataIndex: 'materialOther'},
        { title: '库存', dataIndex: 'stock'},
        { title: '单位', dataIndex: 'unit'},
        { title: '序列号', dataIndex: 'snList'},
        { title: '批号', dataIndex: 'batchNumber'},
        { title: '有效期', dataIndex: 'expirationDate'},
        { title: '多属性', dataIndex: 'sku'},
        { title: '数量', dataIndex: 'operNumber'},
        { title: '单价', dataIndex: 'unitPrice'},
        { title: '金额', dataIndex: 'allPrice'},
        { title: '税率(%)', dataIndex: 'taxRate'},
        { title: '税额', dataIndex: 'taxMoney'},
        { title: '价税合计', dataIndex: 'taxLastMoney'},
        { title: '重量', dataIndex: 'weight'},
        { title: '备注', dataIndex: 'remark'}
      ],
      otherInColumns: [
        { title: '仓库名称', dataIndex: 'depotName'},
        { title: '条码', dataIndex: 'barCode'},
        { title: '名称', dataIndex: 'name'},
        { title: '规格', dataIndex: 'standard'},
        { title: '型号', dataIndex: 'model'},
        { title: '颜色', dataIndex: 'color'},
        { title: '扩展信息', dataIndex: 'materialOther'},
        { title: '库存', dataIndex: 'stock'},
        { title: '单位', dataIndex: 'unit'},
        { title: '序列号', dataIndex: 'snList'},
        { title: '批号', dataIndex: 'batchNumber'},
        { title: '有效期', dataIndex: 'expirationDate'},
        { title: '多属性', dataIndex: 'sku'},
        { title: '数量', dataIndex: 'operNumber'},
        { title: '单价', dataIndex: 'unitPrice'},
        { title: '金额', dataIndex: 'allPrice'},
        { title: '重量', dataIndex: 'weight'},
        { title: '备注', dataIndex: 'remark'}
      ],
      otherOutColumns: [
        { title: '仓库名称', dataIndex: 'depotName'},
        { title: '条码', dataIndex: 'barCode'},
        { title: '名称', dataIndex: 'name'},
        { title: '规格', dataIndex: 'standard'},
        { title: '型号', dataIndex: 'model'},
        { title: '颜色', dataIndex: 'color'},
        { title: '扩展信息', dataIndex: 'materialOther'},
        { title: '库存', dataIndex: 'stock'},
        { title: '单位', dataIndex: 'unit'},
        { title: '序列号', dataIndex: 'snList'},
        { title: '批号', dataIndex: 'batchNumber'},
        { title: '有效期', dataIndex: 'expirationDate'},
        { title: '多属性', dataIndex: 'sku'},
        { title: '数量', dataIndex: 'operNumber'},
        { title: '单价', dataIndex: 'unitPrice'},
        { title: '金额', dataIndex: 'allPrice'},
        { title: '重量', dataIndex: 'weight'},
        { title: '备注', dataIndex: 'remark'}
      ],
      allocationOutColumns: [
        { title: '仓库名称', dataIndex: 'depotName'},
        { title: '条码', dataIndex: 'barCode'},
        { title: '名称', dataIndex: 'name'},
        { title: '规格', dataIndex: 'standard'},
        { title: '型号', dataIndex: 'model'},
        { title: '颜色', dataIndex: 'color'},
        { title: '扩展信息', dataIndex: 'materialOther'},
        { title: '库存', dataIndex: 'stock'},
        { title: '调入仓库', dataIndex: 'anotherDepotName'},
        { title: '单位', dataIndex: 'unit'},
        { title: '多属性', dataIndex: 'sku'},
        { title: '数量', dataIndex: 'operNumber'},
        { title: '单价', dataIndex: 'unitPrice'},
        { title: '金额', dataIndex: 'allPrice'},
        { title: '重量', dataIndex: 'weight'},
        { title: '备注', dataIndex: 'remark'}
      ],
      assembleColumns: [
        { title: '商品类型', dataIndex: 'mType'},
        { title: '仓库名称', dataIndex: 'depotName'},
        { title: '条码', dataIndex: 'barCode'},
        { title: '名称', dataIndex: 'name'},
        { title: '规格', dataIndex: 'standard'},
        { title: '型号', dataIndex: 'model'},
        { title: '颜色', dataIndex: 'color'},
        { title: '扩展信息', dataIndex: 'materialOther'},
        { title: '库存', dataIndex: 'stock'},
        { title: '单位', dataIndex: 'unit'},
        { title: '多属性', dataIndex: 'sku'},
        { title: '数量', dataIndex: 'operNumber'},
        { title: '单价', dataIndex: 'unitPrice'},
        { title: '金额', dataIndex: 'allPrice'},
        { title: '备注', dataIndex: 'remark'}
      ],
      disassembleColumns: [
        { title: '商品类型', dataIndex: 'mType'},
        { title: '仓库名称', dataIndex: 'depotName'},
        { title: '条码', dataIndex: 'barCode'},
        { title: '名称', dataIndex: 'name'},
        { title: '规格', dataIndex: 'standard'},
        { title: '型号', dataIndex: 'model'},
        { title: '颜色', dataIndex: 'color'},
        { title: '扩展信息', dataIndex: 'materialOther'},
        { title: '库存', dataIndex: 'stock'},
        { title: '单位', dataIndex: 'unit'},
        { title: '多属性', dataIndex: 'sku'},
        { title: '数量', dataIndex: 'operNumber'},
        { title: '单价', dataIndex: 'unitPrice'},
        { title: '金额', dataIndex: 'allPrice'},
        { title: '备注', dataIndex: 'remark'}
      ],
      stockCheckReplayColumns: [
        { title: '仓库名称', dataIndex: 'depotName'},
        { title: '条码', dataIndex: 'barCode'},
        { title: '名称', dataIndex: 'name'},
        { title: '规格', dataIndex: 'standard'},
        { title: '型号', dataIndex: 'model'},
        { title: '扩展信息', dataIndex: 'materialOther'},
        { title: '库存', dataIndex: 'stock'},
        { title: '单位', dataIndex: 'unit'},
        { title: '多属性', dataIndex: 'sku'},
        { title: '数量', dataIndex: 'operNumber'},
        { title: '单价', dataIndex: 'unitPrice'},
        { title: '金额', dataIndex: 'allPrice'},
        { title: '备注', dataIndex: 'remark'}
      ]
    }
  },
  created () {
    let realScreenWidth = window.screen.width
    this.width = realScreenWidth<1500?'1200px':'1550px'
    this.tableWidth = {
      'width': realScreenWidth<1500?'1150px':'1500px'
    }
    this.tableWidthRetail = {
      'width': realScreenWidth<1500?'800px':'1100px'
    }
  },
  methods: {
    getImgUrl(fileName,size) {
      if(fileName && fileName.split(',')) {
        return getFileAccessHttpUrl('systemConfig/static/' + fileName.split(',')[size])
      } else {
        return ''
      }
    },
    initSetting(record, type, ds) {
      if (type === '零售出库') {
        this.defColumns = this.retailOutColumns
      } else if (type === '零售退货入库') {
        this.defColumns = this.retailBackColumns
      } else if (type === '采购订单') {
        this.defColumns = this.purchaseOrderColumns
      } else if (type === '采购入库') {
        this.defColumns = this.purchaseInColumns
      } else if (type === '采购退货出库') {
        this.defColumns = this.purchaseBackColumns
      } else if (type === '销售订单') {
        this.defColumns = this.saleOrderColumns
      } else if (type === '销售出库') {
        this.defColumns = this.saleOutColumns
      } else if (type === '销售退货入库') {
        this.defColumns = this.saleBackColumns
      } else if (type === '其它入库') {
        this.defColumns = this.otherInColumns
      } else if (type === '其它出库') {
        this.defColumns = this.otherOutColumns
      } else if (type === '调拨出库') {
        this.defColumns = this.allocationOutColumns
      } else if (type === '组装单') {
        this.defColumns = this.assembleColumns
      } else if (type === '拆卸单') {
        this.defColumns = this.disassembleColumns
      } else if (type === '盘点复盘') {
        this.defColumns = this.stockCheckReplayColumns
      }
      //判断序列号、批号、有效期、多属性是否有值
      let needAddkeywords = []
      for (let i = 0; i < ds.length; i++) {
        if(ds[i].snList) {
          needAddkeywords.push('snList')
        }
        if(ds[i].batchNumber) {
          needAddkeywords.push('batchNumber')
        }
        if(ds[i].expirationDate) {
          needAddkeywords.push('expirationDate')
        }
        if(ds[i].sku) {
          needAddkeywords.push('sku')
        }
        if(ds[i].weight) {
          needAddkeywords.push('weight')
        }
      }
      if(record.status === '3') {
        //部分采购|部分销售的时候显示全部列
        this.columns = this.defColumns
      } else if(record.purchaseStatus === '3') {
        //将已出库的标题转为已采购，针对销售订单转采购订单的场景
        let currentCol = []
        for(let i=0; i<this.defColumns.length; i++){
          let info = {}
          info.title = this.defColumns[i].title
          info.dataIndex = this.defColumns[i].dataIndex
          info.width = this.defColumns[i].width
          if(this.defColumns[i].dataIndex === 'finishNumber') {
            info.title = '已采购'
          }
          currentCol.push(info)
        }
        this.columns = currentCol
      } else {
        let currentCol = []
        for(let i=0; i<this.defColumns.length; i++){
          //移除列
          let needRemoveKeywords = ['finishNumber','snList','batchNumber','expirationDate','sku','weight']
          if(needRemoveKeywords.indexOf(this.defColumns[i].dataIndex)===-1) {
            let info = {}
            info.title = this.defColumns[i].title
            info.dataIndex = this.defColumns[i].dataIndex
            info.width = this.defColumns[i].width
            currentCol.push(info)
          }
          //添加有数据的列
          if(needAddkeywords.indexOf(this.defColumns[i].dataIndex)>-1) {
            let info = {}
            info.title = this.defColumns[i].title
            info.dataIndex = this.defColumns[i].dataIndex
            info.width = this.defColumns[i].width
            currentCol.push(info)
          }
        }
        this.columns = currentCol
      }
    },
    initPlatform() {
      getPlatformConfigByKey({"platformKey": "bill_print_flag"}).then((res)=> {
        if (res && res.code === 200) {
          if(this.billType === '零售出库'||this.billType === '零售退货入库'||
              this.billType === '采购订单'||this.billType === '采购入库'||this.billType === '采购退货出库'||
              this.billType === '销售订单'||this.billType === '销售出库'||this.billType === '销售退货入库') {
            this.billPrintFlag = res.data.platformValue==='1'?true:false
          }
        }
      })
    },
    getSystemConfig() {
      getCurrentSystemConfig().then((res) => {
        if(res.code === 200 && res.data){
          this.purchaseBySaleFlag = res.data.purchaseBySaleFlag==='1'?true:false
          let multiBillType = res.data.multiBillType
          let multiLevelApprovalFlag = res.data.multiLevelApprovalFlag
          this.checkFlag = getCheckFlag(multiBillType, multiLevelApprovalFlag, this.prefixNo)
        }
      })
    },
    getBillListByLinkNumber(number) {
      getAction('/depotHead/getBillListByLinkNumber', {number: number}).then(res => {
        if(res && res.code === 200){
          this.linkNumberList = res.data
        }
      })
    },
    getFinancialBillNoByBillId(billId) {
      getAction('/accountHead/getFinancialBillNoByBillId', {billId: billId}).then(res => {
        if(res && res.code === 200){
          this.financialBillNoList = res.data
        }
      })
    },
    show(record, type, prefixNo, saleOrderDetailScene) {
      this.saleOrderDetailScene = saleOrderDetailScene || ''
      //查询单条单据信息
      findBillDetailByNumber({ number: record.number||record.id }).then((res) => {
        if (res && res.code === 200) {
          let item = res.data
          this.billType = type
          this.prefixNo = prefixNo
          //附件下载
          this.fileList = item.fileName
          if(item.fileName){
            this.saleFileList=item.fileName.split(',')
          }
          this.visible = true
          this.modalStyle = 'top:20px;height: 95%;'
          this.model = Object.assign({}, item)
          this.model.operTimeStr = moment(item.operTime).format("YYYY-MM-DD HH:mm:ss");
          this.model.salesManStr = item.salesMan;

          if (this.model.backAmount) {
            this.model.getAmount = (this.model.changeAmount + this.model.backAmount).toFixed(2)
          } else {
            this.model.getAmount = this.model.changeAmount
          }
          this.model.debt = (this.model.discountLastMoney + this.model.otherMoney - (this.model.deposit + this.model.changeAmount)).toFixed(2)
          this.$nextTick(() => {
            this.form.setFieldsValue(pick(this.model, 'id'))
          });
          let showType = 'basic'
          if (item.status === '3') {
            showType = 'basic'
          } else if (item.purchaseStatus === '3') {
            showType = 'purchase'
          }
          let params = {
            headerId: this.model.id,
            mpList: getMpListShort(Vue.ls.get('materialPropertyList')),  //扩展属性
            linkType: showType,
            isReadOnly: '1'
          }
          let url = this.readOnly ? this.url.detailList : this.url.detailList;
          this.requestSubTableData(item, type, url, params);
          this.initPlatform()
          // this.getSystemConfig()
          // this.getBillListByLinkNumber(this.model.number)
          // if(!this.model.id){
          //   this.getFinancialBillNoByBillId(this.model.id)
          // }
        }
      })
    },
    requestSubTableData(record, type, url, params, success) {
      if (!params || params.headerId === undefined || params.headerId === null || params.headerId === '') {
        this.dataSource = []
        this.loading = false
        return
      }
      this.loading = true
      if(type=='销售订单'){
        getAction(this.url.detailList1, params).then(res => {
          if(res && res.code === 200){
            this.dataSource = res.data.rows
            this.initSetting(record, type, this.dataSource)
            typeof success === 'function' ? success(res) : ''
          }
        }).finally(() => {
          this.loading = false
        })
      }else{
        getAction(url, params).then(res => {
          if(res && res.code === 200){
            this.dataSource = res.data.rows
            this.initSetting(record, type, this.dataSource)
            typeof success === 'function' ? success(res) : ''
          }
        }).finally(() => {
          this.loading = false
        })
      }
    },
    handleBackCheck() {
      let that = this
      this.$confirm({
        title: "确认操作",
        content: "是否对该单据进行反审核?",
        onOk: function () {
          that.loading = true
          postAction(that.url.batchSetStatusUrl, {status: '0', ids: that.model.id}).then((res) => {
            if(res.code === 200){
              that.$emit('ok')
              that.loading = false
              that.close()
            } else {
              that.$message.warning(res.data.message)
              that.loading = false
            }
          }).finally(() => {
          })
        }
      })
    },
    handleCancel() {
      this.close()
    },
    close() {
      this.$emit('close')
      this.visible = false
      this.modalStyle = ''
    },
    myHandleDetail(billNumber) {
      findBillDetailByNumber({ number: billNumber }).then((res) => {
        if (res && res.code === 200) {
          let type = res.data.type === "其它"? "":res.data.type
          this.show(res.data, res.data.subType + type);
          this.title = res.data.subType + type + "-详情";
        }
      })
    },
    myHandleFinancialDetail(billNo) {
      let that = this
      findFinancialDetailByNumber({ billNo: billNo }).then((res) => {
        if (res && res.code === 200) {
          if(that.$refs.financialDetailModal) {
            that.$refs.financialDetailModal.show(res.data, res.data.type);
            that.$refs.financialDetailModal.title= res.data.type + "-详情";
          }
        }
      })
    },
    //三联打印预览
    handlePrint() {
      getPlatformConfigByKey({"platformKey": "bill_print_url"}).then((res)=> {
        if (res && res.code === 200) {
          let billPrintUrl = res.data.platformValue + '?no=' + this.model.number
          let billPrintHeight = this.dataSource.length*50 + 600
          this.$refs.modalDetail.show(this.model, billPrintUrl, billPrintHeight)
          this.$refs.modalDetail.title = this.billType + "-三联打印预览"
        }
      })
    },
    //零售出库|零售退货入库
    retailExportExcel() {
      let aoa = []
      aoa = [['会员卡号：', this.model.organName, '', '单据日期：', this.model.operTimeStr, '', '单据编号：', this.model.number],[]]
      let title = ['仓库名称', '条码', '名称', '规格', '型号', '颜色', '扩展信息', '库存', '单位', '序列号', '批号', '有效期', '多属性', '数量', '单价', '金额', '备注']
      aoa.push(title)
      for (let i = 0; i < this.dataSource.length; i++) {
        let ds = this.dataSource[i]
        let item = [ds.depotName, ds.barCode, ds.name, ds.standard, ds.model, ds.color, ds.materialOther, ds.stock, ds.unit,
          ds.snList, ds.batchNumber, ds.expirationDate, ds.sku, ds.operNumber, ds.unitPrice, ds.allPrice, ds.remark]
        aoa.push(item)
      }
      openDownloadDialog(sheet2blob(aoa), this.billType + '_' + this.model.number)
    },
    //采购订单|销售订单
    orderExportExcel() {
      let aoa = []
      let finishType = ''
      let organType = ''
      if(this.billType === '采购订单') {
        finishType = '已入库'
        organType = '供应商：'
      } else if(this.billType === '销售订单') {
        finishType = '已出库'
        organType = '客户：'
      }
      aoa = [['销售人员：', this.model.salesManStr, '', '单据日期：', this.model.operTimeStr, '', '单据编号：', this.model.number],[]]
      let title = ['货品编码', '货品名称', '颜色', 'S', 'M', 'L', 'XL', '2XL', '3XL', '4XL', '5XL', '6XL', '7XL', 'XS', '数量']
      aoa.push(title)
      for (let i = 0; i < this.dataSource.length; i++) {
        let ds = this.dataSource[i]
        let item = [ds.commodityNo, ds.commodityName, ds.color, ds.size1, ds.size2, ds.size3, ds.size4, ds.size5, ds.size6,
          ds.size7, ds.size8, ds.size9, ds.size10, ds.size11, ds.numbers]
        aoa.push(item)
      }
      aoa.push([])
      aoa.push(['下单备注：', this.model.orderRemark])
      aoa.push([])
      aoa.push(['开单人(签名)：', '','','', '出库人(签名)：', '','','', '印刷人确认(签名)：', ''])
      openDownloadDialog(sheet2blob(aoa), this.billType + '_' + this.model.number)
    },
    //采购入库|采购退货出库|销售出库|销售退货入库
    purchaseSaleExportExcel() {
      let aoa = []
      let organType = ''
      if(this.billType === '采购入库' || this.billType === '采购退货出库') {
        organType = '供应商：'
      } else if(this.billType === '销售出库' || this.billType === '销售退货入库') {
        organType = '客户：'
      }
      aoa = [[organType, this.model.organName, '', '单据日期：', this.model.operTimeStr, '', '单据编号：', this.model.number, '', '关联单号：', this.model.linkNumber],[]]
      let title = ['仓库名称', '条码', '名称', '规格', '型号', '颜色', '扩展信息', '库存', '单位', '序列号', '批号', '有效期', '多属性', '数量', '单价', '金额', '税率(%)', '税额', '价税合计', '重量', '备注']
      aoa.push(title)
      for (let i = 0; i < this.dataSource.length; i++) {
        let ds = this.dataSource[i]
        let item = [ds.depotName, ds.barCode, ds.name, ds.standard, ds.model, ds.color, ds.materialOther, ds.stock, ds.unit,
          ds.snList, ds.batchNumber, ds.expirationDate, ds.sku, ds.operNumber, ds.unitPrice, ds.allPrice, ds.taxRate, ds.taxMoney, ds.taxLastMoney, ds.weight, ds.remark]
        aoa.push(item)
      }
      openDownloadDialog(sheet2blob(aoa), this.billType + '_' + this.model.number)
    },
    //其它入库|其它出库
    otherExportExcel() {
      let aoa = []
      let organType = ''
      if(this.billType === '其它入库') {
        organType = '供应商：'
      } else if(this.billType === '其它出库') {
        organType = '客户：'
      }
      aoa = [[organType, this.model.organName, '', '单据日期：', this.model.operTimeStr, '', '单据编号：', this.model.number],[]]
      let title = ['仓库名称', '条码', '名称', '规格', '型号', '颜色', '扩展信息', '库存', '单位', '序列号', '批号', '有效期', '多属性', '数量', '单价', '金额', '备注']
      aoa.push(title)
      for (let i = 0; i < this.dataSource.length; i++) {
        let ds = this.dataSource[i]
        let item = [ds.depotName, ds.barCode, ds.name, ds.standard, ds.model, ds.color, ds.materialOther, ds.stock, ds.unit,
          ds.snList, ds.batchNumber, ds.expirationDate, ds.sku, ds.operNumber, ds.unitPrice, ds.allPrice, ds.remark]
        aoa.push(item)
      }
      openDownloadDialog(sheet2blob(aoa), this.billType + '_' + this.model.number)
    },
    //调拨出库
    allocationOutExportExcel() {
      let aoa = []
      aoa = [['单据日期：', this.model.operTimeStr, '', '单据编号：', this.model.number],[]]
      let title = ['仓库名称', '条码', '名称', '规格', '型号', '颜色', '扩展信息', '库存', '调入仓库', '单位', '多属性', '数量', '单价', '金额', '备注']
      aoa.push(title)
      for (let i = 0; i < this.dataSource.length; i++) {
        let ds = this.dataSource[i]
        let item = [ds.depotName, ds.barCode, ds.name, ds.standard, ds.model, ds.color, ds.materialOther, ds.stock, ds.anotherDepotName, ds.unit,
          ds.sku, ds.operNumber, ds.unitPrice, ds.allPrice, ds.remark]
        aoa.push(item)
      }
      openDownloadDialog(sheet2blob(aoa), this.billType + '_' + this.model.number)
    },
    //组装单|拆卸单
    assembleExportExcel() {
      let aoa = []
      aoa = [['单据日期：', this.model.operTimeStr, '', '单据编号：', this.model.number],[]]
      let title = ['商品类型', '仓库名称', '条码', '名称', '规格', '型号', '颜色', '扩展信息', '库存', '单位', '多属性', '数量', '单价', '金额', '备注']
      aoa.push(title)
      for (let i = 0; i < this.dataSource.length; i++) {
        let ds = this.dataSource[i]
        let item = [ds.mType, ds.depotName, ds.barCode, ds.name, ds.standard, ds.model, ds.color, ds.materialOther, ds.stock, ds.unit,
          ds.sku, ds.operNumber, ds.unitPrice, ds.allPrice, ds.remark]
        aoa.push(item)
      }
      openDownloadDialog(sheet2blob(aoa), this.billType + '_' + this.model.number)
    },
    //盘点复盘
    stockCheckReplayExportExcel() {
      let aoa = []
      aoa = [['单据日期：', this.model.operTimeStr, '', '单据编号：', this.model.number, '', '关联单据：', this.model.linkNumber],[]]
      let title = ['仓库名称', '条码', '名称', '规格', '型号', '扩展信息', '库存', '单位', '多属性', '数量', '单价', '金额', '备注']
      aoa.push(title)
      for (let i = 0; i < this.dataSource.length; i++) {
        let ds = this.dataSource[i]
        let item = [ds.depotName, ds.barCode, ds.name, ds.standard, ds.model, ds.materialOther, ds.stock, ds.unit,
          ds.sku, ds.operNumber, ds.unitPrice, ds.allPrice, ds.remark]
        aoa.push(item)
      }
      openDownloadDialog(sheet2blob(aoa), this.billType + '_' + this.model.number)
    }
  }
}
</script>

<style scoped>

</style>