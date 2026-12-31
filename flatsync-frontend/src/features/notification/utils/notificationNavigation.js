/**
 * Strict allowlisted navigation mapper for notifications.
 * Prevents open redirects by mapping only known referenceType + notification type pairs.
 */
export function resolveNotificationRoute(notification) {
  if (!notification) return '/notifications';
  const refType = notification.referenceType;
  const refId = notification.referenceId;
  const type = notification.type;

  if (type === 'CONNECTION_REQUEST_RECEIVED' || refType === 'CONNECTION_REQUEST') {
    return '/find-flatmate/requests';
  }
  if (type === 'CONNECTION_REQUEST_ACCEPTED' || refType === 'CONNECTION') {
    return '/find-flatmate/connections';
  }
  if (
    refType === 'CONVERSATION'
    || type === 'NEW_MESSAGE'
    || type === 'PROPERTY_ENQUIRY_RECEIVED'
    || type === 'PROPERTY_ENQUIRY_ACCEPTED'
    || type === 'PROPERTY_ENQUIRY_DECLINED'
  ) {
    return refId ? `/messages/${refId}` : '/messages';
  }
  if (
    refType === 'LISTING'
    || type === 'LISTING_PUBLISHED'
    || type === 'LISTING_PAUSED'
    || type === 'LISTING_OCCUPIED'
    || type === 'LISTING_EXPIRED'
  ) {
    if (refId && type === 'LISTING_PUBLISHED') {
      return `/listings/${refId}/preview`;
    }
    return '/listings';
  }
  if (
    refType === 'EXPENSE'
    || refType === 'SETTLEMENT'
    || (type && (type.startsWith('EXPENSE_') || type.startsWith('SETTLEMENT_')))
  ) {
    return '/expenses';
  }
  if (
    refType === 'TASK'
    || refType === 'TASK_SWAP'
    || refType === 'TASK_SCHEDULE'
    || (type && type.startsWith('TASK_'))
  ) {
    return '/tasks';
  }
  if (
    refType === 'HOUSEHOLD'
    || refType === 'HOUSEHOLD_JOIN_REQUEST'
    || refType === 'HOUSEHOLD_INVITATION'
    || refType === 'HOUSEHOLD_TRANSFER'
    || (type && type.startsWith('HOUSEHOLD_'))
  ) {
    return '/my-flat';
  }
  if (refType === 'SECURITY' || type === 'SECURITY_ALERT') {
    return '/settings';
  }
  return '/notifications';
}
