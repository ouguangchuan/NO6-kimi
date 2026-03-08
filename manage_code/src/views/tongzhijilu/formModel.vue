<template>
	<el-dialog :title="formTitle" v-model="formVisible" :before-close="formCancel" width="700px">
		<el-form ref="formRef" :model="form" label-width="120px">
			<el-form-item label="预约编号">
				<el-input v-model="form.yuyuebianhao" readonly></el-input>
			</el-form-item>
			<el-form-item label="用户账号">
				<el-input v-model="form.zhanghao" readonly></el-input>
			</el-form-item>
			<el-form-item label="手机号">
				<el-input v-model="form.shouji" readonly></el-input>
			</el-form-item>
			<el-form-item label="医生账号">
				<el-input v-model="form.yishengzhanghao" readonly></el-input>
			</el-form-item>
			<el-form-item label="通知类型">
				<el-tag :type="getTongzhiTypeTag(form.tongzhileixing)">
					{{form.tongzhileixingmingcheng}}
				</el-tag>
			</el-form-item>
			<el-form-item label="通知内容">
				<el-input type="textarea" v-model="form.tongzhineirong" :rows="3" readonly></el-input>
			</el-form-item>
			<el-form-item label="就诊时间">
				<el-input v-model="form.jiuzhenshijian" readonly></el-input>
			</el-form-item>
			<el-form-item label="计划发送时间">
				<el-input v-model="form.jihuafasongshijian" readonly></el-input>
			</el-form-item>
			<el-form-item label="实际发送时间">
				<el-input v-model="form.shijifasongshijian" readonly></el-input>
			</el-form-item>
			<el-form-item label="发送状态">
				<el-tag :type="getStatusTag(form.fasongzhuangtai)">
					{{form.fasongzhuangtaimingcheng}}
				</el-tag>
			</el-form-item>
			<el-form-item label="重试次数">
				<el-input v-model="form.chongshicishu" readonly></el-input>
			</el-form-item>
			<el-form-item label="失败原因" v-if="form.fasongzhuangtai == 2">
				<el-input type="textarea" v-model="form.shibaiyuanyin" :rows="2" readonly style="color: #f56c6c;"></el-input>
			</el-form-item>
		</el-form>
		<template #footer>
			<span class="dialog-footer">
				<el-button @click="formCancel">关闭</el-button>
				<el-button type="success" @click="retryClick" v-if="form.fasongzhuangtai == 2">重试发送</el-button>
			</span>
		</template>
	</el-dialog>
</template>
<script setup>
	import {
		reactive,
		ref,
		getCurrentInstance,
	} from 'vue'
	import {
		ElMessage
	} from 'element-plus'

	const context = getCurrentInstance()?.appContext.config.globalProperties;
	const formRef = ref(null)
	const formVisible = ref(false)
	const formTitle = ref('')
	const form = ref({})

	const tableName = 'tongzhijilu'

	// 打开弹窗
	const init = (id = null, type = 'info') => {
		if (id) {
			formTitle.value = type === 'info' ? '查看详情' : '编辑'
			getInfo(id)
		}
		formVisible.value = true
	}

	// 获取详情
	const getInfo = (id) => {
		context.$http({
			url: `${tableName}/info/${id}`,
			method: 'get'
		}).then(res => {
			form.value = res.data.data
		})
	}

	// 关闭弹窗
	const formCancel = () => {
		formVisible.value = false
		form.value = {}
	}

	// 获取状态标签类型
	const getStatusTag = (status) => {
		switch(status) {
			case 0: return 'info'
			case 1: return 'success'
			case 2: return 'danger'
			default: return ''
		}
	}

	// 获取通知类型标签类型
	const getTongzhiTypeTag = (type) => {
		switch(type) {
			case 1: return 'success'
			case 2: return 'warning'
			case 3: return 'primary'
			case 4: return 'danger'
			default: return ''
		}
	}

	// 重试发送
	const retryClick = () => {
		context.$http({
			url: `${tableName}/retry/${form.value.id}`,
			method: 'post'
		}).then(res => {
			ElMessage.success('重试成功')
			getInfo(form.value.id)
			emit('formModelChange')
		})
	}

	const emit = defineEmits(['formModelChange'])

	defineExpose({
		init
	})
</script>
<style lang="scss" scoped>
</style>
