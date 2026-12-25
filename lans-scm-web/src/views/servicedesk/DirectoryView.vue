<script setup lang="ts">
/**
 * 目录路由 /servicedesk 的组件。目录菜单没有 component，addAsyncRoutes 会取 views/servicedesk
 * 下排在第一的文件，大写文件名排在小写子目录之前。子菜单排序号小于目录时，页面嵌在这里渲染。
 */
</script>

<template>
  <router-view />
</template>
