<script setup lang="ts">
import { onMounted, reactive, ref, watch, computed } from "vue";
import { http_get, http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";
import { FormRules } from "element-plus";
import { DeptType, InventoryType, getInventoryTypeText, list_inventory_types } from "@/utils/Common";
const props = defineProps(["deptId", "inventoryId", "type"]);
const list_data = ref([]);
const loading = ref(false);
// const isMdCk = props.deptId == -9997;
const isMdCk = computed(() => props.deptId == -9997);

//所有仓库都有属性(自己/代管)
// const columns: TableColumnList = [
//   {
//     label: "序号",
//     type: "index",
//     align: "left"
//   },
//   {
//     label: "名称",
//     prop: "inventoryName",
//     minWidth: 120
//   },
//   {
//     label: "属性",
//     prop: "type",
//     width: 100,
//     hide: !isMdCk.value,
//     formatter: row => getInventoryTypeText(row.type)
//   },
//   {
//     label: "联系人",
//     prop: "linkman",
//     minWidth: 120
//   },
//   {
//     label: "电话",
//     prop: "mobile",
//     minWidth: 120
//   }
// ];

const columns = computed<TableColumnList>(() => [
  {
    label: "序号",
    type: "index",
    align: "left"
  },
  {
    label: "名称",
    prop: "inventoryName",
    minWidth: 120
  },
  {
    label: "属性",
    prop: "type",
    width: 100,
    hide: !isMdCk.value, // 注意这里要 .value
    formatter: row => getInventoryTypeText(row.type)
  },
  {
    label: "联系人",
    prop: "linkman",
    minWidth: 120
  },
  {
    label: "电话",
    prop: "mobile",
    minWidth: 120
  }
]);
onMounted(() => {
  onSearch();
});
// const title = props.type == DeptType.PSZX ? "配送中心" : "加工中心";
let title = "";
let url = "";
if (props.type == DeptType.PSZX) {
  title = "配送中心";
  url = "/inventory/saveOrUpdate_pszx";
} else if (props.type == DeptType.ProcessingCenter) {
  title = "加工中心";
  url = "/inventory/saveOrUpdate_jgzx";
} else {
  title = "仓库";
}

const onSearch = async () => {
  // console.log("deptId:"+props.deptId,"inventoryId:"+props.inventoryId,"type:"+props.type)
  loading.value = true;
  const { data } = await http_get_array("/inventory/listByDeptId", {
    deptId: props.deptId,
    inventoryId: props.inventoryId
  });
  list_data.value = data;
  loading.value = false;
};
const handleCurrentChange = row => {
  if (row) {
    editFormData.value = row;
  }
};
const dialogVisible = ref(false);
const onEdit = () => {
  console.log(editFormData.value.id);
  // console.log("deptId:"+props.deptId,"inventoryId:"+props.inventoryId,"type:"+props.type)
  if (!editFormData.value.id) {
    message("请选择一条数据", { type: "warning" });
  } else {
    //没有属性时默认为自己
    if (editFormData.value.type == null) {
      editFormData.value.type = InventoryType.SELF;
    }
    dialogVisible.value = true;
  }
};
watch(
  () => props.inventoryId,
  () => {
    // console.log("数据改变了：："+props.inventoryId)
    onSearch();
  }
);
const onSave = () => {
  editFormData.value = {};
  // ref_editForm.value.resetFields()
  dialogVisible.value = true;
};
const editFormData = ref<any>({});
const editFormRules = reactive<FormRules>({
  inventoryName: [
    { required: true, message: "名称不能为空", trigger: "blur" },
    { min: 2, max: 10, message: "名称在 2 到 10 个字符", trigger: "blur" }
  ]
});
const ref_editForm = ref();
const ref_table = ref();
const dialog_cancel = () => {
  dialogVisible.value = false;
  editFormData.value = { inventoryName: "", linkman: "", mobile: "" };
  ref_editForm.value.resetFields();
  ref_table.value.getTableRef().setCurrentRow();
};

const dialog_submit = () => {
  ref_editForm.value.validate(valid => {
    if (valid) {
      //加工中心需要多个仓库时候,应当直接用上述的url吧????

      // let url = "";
      if (editFormData.value.id > 0) {
        url = "/inventory/update";
      }
      // else {
      //   //新增
      //   url = "/inventory/saveOrUpdate_pszx";
      // }
      http_post(url, editFormData.value)
        .then(res => {
          message("更新修改成功", { type: "success" });
          dialog_cancel();
          onSearch();
        })
        .finally(() => {
          loading.value = false;
        });
    }
  });
};
</script>

<template>
  <div class="bg-white">
    <div class="flex justify-end p-2">
      <el-button size="small" @click="onEdit">修改</el-button>
      <el-button v-if="type == DeptType.PSZX || type == DeptType.ProcessingCenter" size="small" @click="onSave"
        >新增</el-button
      >
    </div>
    <pure-table
      ref="ref_table"
      :border="true"
      adaptive
      :adaptiveConfig="{ offsetBottom: 56 }"
      size="small"
      highlight-current-row
      :data="list_data"
      :columns="columns"
      :loading="loading"
      row-key="id"
      @current-change="handleCurrentChange" />
    <!--编辑的dialog-->
    <el-dialog v-model="dialogVisible" :title="title" width="40%">
      <el-form ref="ref_editForm" :model="editFormData" :rules="editFormRules" label-width="82px">
        <el-form-item label="名称" prop="inventoryName">
          <el-input v-model="editFormData.inventoryName" clearable placeholder="请输入名称" />
        </el-form-item>
        <el-form-item v-if="isMdCk" label="属性">
          <el-radio-group v-model="editFormData.type">
            <el-radio v-for="item in list_inventory_types" :key="item.value" :value="item.value">
              {{ item.label }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="联系人">
          <el-input v-model="editFormData.linkman" clearable placeholder="请输入联系人" />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="editFormData.mobile" clearable placeholder="请输入电话" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button type="primary" plain size="small" @click="dialog_cancel">取消</el-button>
        <el-button type="primary" size="small" @click="dialog_submit">修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss"></style>
