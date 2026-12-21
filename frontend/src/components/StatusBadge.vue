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

const labelMaps = {
  order: ORDER_STATUS_LABELS,
  payment: PAYMENT_STATUS_LABELS,
  rider: RIDER_STATUS_LABELS,
  senderType: SENDER_TYPE_LABELS,
  role: ROLE_LABELS,
  user: USER_STATUS_LABELS,
}

const label = computed(() => labelMaps[props.kind]?.[props.value] ?? props.value ?? '—')

const tone = computed(() => {
  if (props.kind === 'order') {
    switch (props.value) {
      case 'PENDING_PAYMENT':
        return 'warning'
      case 'WAITING_RIDER':
        return 'info'
      case 'ACCEPTED':
      case 'PICKED_UP':
        return 'primary'
      case 'DELIVERED':
      case 'COMPLETED':
        return 'success'
      case 'CANCELLED':
        return 'muted'
      default:
        return 'neutral'
    }
  }
  if (props.kind === 'payment') {
    switch (props.value) {
      case 'UNPAID':
        return 'warning'
      case 'PAID':
        return 'success'
      case 'REFUNDED':
        return 'muted'
      default:
        return 'neutral'
    }
  }
  if (props.kind === 'rider') {
    switch (props.value) {
      case 'PENDING':
        return 'warning'
      case 'APPROVED':
        return 'success'
      case 'REJECTED':
        return 'danger'
      default:
        return 'neutral'
    }
  }
  if (props.kind === 'user') {
    switch (props.value) {
      case 'ACTIVE':
        return 'success'
      case 'DISABLED':
        return 'danger'
      default:
        return 'neutral'
    }
  }
  return 'neutral'
})
</script>

<template>
  <span class="badge" :class="`badge-${tone}`">{{ label }}</span>
</template>
