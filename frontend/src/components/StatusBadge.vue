<script setup>
import { computed } from 'vue'

import {
  ORDER_STATUS_LABELS,
  PAYMENT_STATUS_LABELS,
  RIDER_STATUS_LABELS,
  ROLE_LABELS,
  SENDER_TYPE_LABELS,
  USER_STATUS_LABELS,
} from '@/utils/format'

const props = defineProps({
  kind: { type: String, required: true },
  value: { type: String, default: '' },
})

const KIND_META = {
  order: {
    labels: ORDER_STATUS_LABELS,
    tones: {
      PENDING_PAYMENT: 'warning',
      WAITING_RIDER: 'info',
      ACCEPTED: 'primary',
      PICKED_UP: 'primary',
      DELIVERED: 'success',
      COMPLETED: 'success',
      CANCELLED: 'muted',
    },
  },
  payment: {
    labels: PAYMENT_STATUS_LABELS,
    tones: { UNPAID: 'warning', PAID: 'success', REFUNDED: 'muted' },
  },
  rider: {
    labels: RIDER_STATUS_LABELS,
    tones: { PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger' },
  },
  senderType: { labels: SENDER_TYPE_LABELS, tones: {} },
  role: { labels: ROLE_LABELS, tones: {} },
  user: {
    labels: USER_STATUS_LABELS,
    tones: { ACTIVE: 'success', DISABLED: 'danger' },
  },
}

const meta = computed(() => KIND_META[props.kind])
const label = computed(
  () => meta.value?.labels?.[props.value] ?? props.value ?? '—',
)
const tone = computed(() => meta.value?.tones?.[props.value] ?? 'neutral')
</script>

<template>
  <span class="badge" :class="`badge-${tone}`">{{ label }}</span>
</template>
