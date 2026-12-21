<script setup>
import { computed } from 'vue'

import { ORDER_STATUS_LABELS } from '@/utils/format'

const props = defineProps({
  order: { type: Object, required: true },
})

const STEPS = [
  { key: 'PENDING_PAYMENT', timeField: 'createdAt' },
  { key: 'WAITING_RIDER', timeField: 'paidAt' },
  { key: 'ACCEPTED', timeField: 'acceptedAt' },
  { key: 'PICKED_UP', timeField: 'pickedUpAt' },
  { key: 'DELIVERED', timeField: 'deliveredAt' },
  { key: 'COMPLETED', timeField: 'completedAt' },
].map((step) => ({ ...step, label: ORDER_STATUS_LABELS[step.key] }))

const STATUS_INDEX = {
  PENDING_PAYMENT: 0,
  WAITING_RIDER: 1,
  ACCEPTED: 2,
  PICKED_UP: 3,
  DELIVERED: 4,
  COMPLETED: 5,
}

const currentStep = computed(() => STATUS_INDEX[props.order.status] ?? -1)

const steps = computed(() => {
  const current = currentStep.value
  return STEPS.map((step, index) => {
    let state = 'pending'
    if (current >= 0) {
      if (index < current) state = 'done'
      else if (index === current) state = 'current'
    }
    return {
      ...step,
      state,
      time: index === 0 ? props.order.createdAt : props.order[step.timeField],
    }
  })
})
</script>

<template>
  <section v-if="order.status !== 'CANCELLED'" class="card">
    <h2 class="card-title">订单进度</h2>
    <ol class="steps">
      <li
        v-for="step in steps"
        :key="step.key"
        class="step"
        :class="`step-${step.state}`"
      >
        <span class="step-dot" aria-hidden="true"></span>
        <div class="step-body">
          <div class="step-title">
            <span>{{ step.label }}</span>
            <span v-if="step.time" class="step-time">{{ step.time }}</span>
          </div>
        </div>
      </li>
    </ol>
  </section>
</template>
