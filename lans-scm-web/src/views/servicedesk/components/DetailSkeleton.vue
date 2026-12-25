<script setup lang="ts">
import ServiceIcon from "./ServiceIcon.vue";
</script>

<template>
  <div class="page-detail status-loading" aria-busy="true">
    <span class="sr" role="status">加载中</span>
    <div class="detail-head" aria-hidden="true">
      <div class="dh-top">
        <span class="icon-btn back"><ServiceIcon name="arrow-left" /></span>
        <i class="bone" style="width: 104px; height: 20px" />
        <i class="bone" style="width: 56px; height: 20px" />
      </div>
      <div class="dh-second">
        <div class="dh-problem"><i class="bone" style="width: 320px; height: 20px" /></div>
        <div class="dh-meta"><i class="bone" style="width: 200px; height: 16px" /></div>
      </div>
    </div>
    <div class="cols panel" aria-hidden="true">
      <div class="col-main">
        <section class="sec sec-timeline">
          <div class="sec-head"><i class="bone" style="width: 88px; height: 20px" /></div>
          <div class="sk-tl">
            <div v-for="i in 4" :key="i" class="sk-rec">
              <span class="sk-dot" />
              <span class="sk-body">
                <i class="bone" style="width: 128px; height: 14px" />
                <i class="bone" style="width: 62%; height: 13px" />
              </span>
              <i class="bone sk-date" />
            </div>
          </div>
        </section>
      </div>
      <div class="col-side">
        <section class="sec sec-client">
          <div class="sk-kv">
            <div v-for="i in 4" :key="i" class="sk-kvrow">
              <i class="bone" style="width: 52px; height: 14px" />
              <i class="bone" style="width: 132px; height: 14px" />
            </div>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>
