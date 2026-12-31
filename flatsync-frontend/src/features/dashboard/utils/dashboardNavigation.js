export function getAttentionRoute(item) {
  if (!item) return '/dashboard';
  if (item.navigateTo) return item.navigateTo;
  switch (item.actionType) {
    case 'REVIEW_SETTLEMENT':
    case 'REVIEW_PAYER_EXPENSE':
    case 'REVIEW_CORRECTION':
    case 'SETTLE_UP':
      return '/expenses';
    case 'COMPLETE_TASK':
    case 'RESPOND_SWAP':
      return '/tasks';
    case 'REVIEW_JOIN_REQUEST':
    case 'REVIEW_ADMIN_TRANSFER':
      return '/my-flat';
    case 'REVIEW_INVITATION':
      return '/join-flat';
    case 'REVIEW_CONNECTION':
      return '/find-flatmate/requests';
    case 'VIEW_ENQUIRY':
      return item.referenceId ? `/messages/${item.referenceId}` : '/messages';
    case 'MANAGE_LISTING':
      return '/listings';
    default:
      return '/dashboard';
  }
}

export function shouldDebounceEvent(eventType) {
  return Boolean(eventType);
}
