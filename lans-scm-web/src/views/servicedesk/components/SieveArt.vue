<script setup lang="ts">
/** 筛选无结果时的细线筛图：原创静态 SVG,造型受 Hairline 的 sieve 启发(MIT, (c) 2026 Lucas Marques),未使用其代码 */
const layers = [
  { y: 96, mesh: false },
  { y: 72, mesh: true },
  { y: 48, mesh: true },
  { y: 24, mesh: true }
];
</script>

<template>
  <svg
    class="sieve"
    aria-hidden="true"
    focusable="false"
    viewBox="0 0 160 128"
    stroke="currentColor"
    stroke-width="1"
    fill="none">
    <defs>
      <pattern id="sd-sieve-net" width="10" height="6" patternUnits="userSpaceOnUse">
        <path d="M0 0L10 6M10 0L0 6" stroke-width=".65" opacity=".7" />
      </pattern>
    </defs>
    <path d="M30 27v68M130 27v68M80 52v65" stroke-dasharray="2 4" opacity=".55" />
    <g v-for="layer in layers" :key="layer.y" :transform="`translate(0 ${layer.y})`">
      <path d="M32 0v9a48 17 0 0 0 96 0V0" fill="var(--surface)" />
      <ellipse cx="80" rx="48" ry="17" fill="var(--surface)" />
      <ellipse cx="80" rx="44" ry="14" />
      <ellipse v-if="layer.mesh" cx="80" cy="2" rx="42" ry="12" fill="url(#sd-sieve-net)" stroke="none" />
      <path d="M32 5a48 17 0 0 0 96 0" opacity=".45" />
    </g>
    <path d="M17 48h8m-4-4v8m114 20h8m-4-4v8" opacity=".6" />
  </svg>
</template>
