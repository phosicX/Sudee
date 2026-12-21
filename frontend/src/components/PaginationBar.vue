<script setup>
const props = defineProps({
  page: { type: Number, required: true },
  totalPages: { type: Number, required: true },
  rangeText: { type: String, default: '' },
  loading: { type: Boolean, default: false },
})

const emit = defineEmits(['change'])
</script>

<template>
  <div class="pagination">
    <span>
      {{ props.rangeText }} · 第 {{ props.page }} / {{ props.totalPages }} 页
    </span>
    <div class="pagination-actions">
      <button
        class="btn btn-secondary btn-sm"
        type="button"
        :disabled="props.page <= 1 || props.loading"
        @click="emit('change', props.page - 1)"
      >
        上一页
      </button>
      <button
        class="btn btn-secondary btn-sm"
        type="button"
        :disabled="props.page >= props.totalPages || props.loading"
        @click="emit('change', props.page + 1)"
      >
        下一页
      </button>
    </div>
  </div>
</template>
