<script setup lang="ts">
import "../styles";

withDefaults(defineProps<{ title?: string; heading?: string; backToOrders?: boolean }>(), {
  title: "没有服务管理权限",
  heading: "服务管理",
  backToOrders: false
});
</script>

<template>
  <div class="sd-root sd-scope">
    <div class="page">
      <div class="page-head">
        <h1>{{ heading }}</h1>
      </div>
      <div class="panel">
        <div class="state" data-testid="denied">
          <h2>{{ title }}</h2>
          <p>请联系管理员开通</p>
          <router-link v-if="backToOrders" class="btn" to="/servicedesk/order">回到服务工单</router-link>
        </div>
      </div>
    </div>
  </div>
</template>
