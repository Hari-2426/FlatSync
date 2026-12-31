# FlatSync — WebSocket (STOMP 1.2) Documentation

## Endpoint & Transport
- **URL**: `ws://localhost:8080/ws` (`wss://` in production)
- **Transport**: Native WebSocket with STOMP 1.2 (`@stomp/stompjs` — no SockJS)
- **Heartbeats**: `15000ms` incoming / `15000ms` outgoing
- **Origin Allowlist**: Explicit `app.cors.allowed-origins`
- **Payload Limits**: `64 KB` message size, `512 KB` send buffer, `4000` characters per text message
- **Single Shared Client**: `flatsync-frontend/src/features/messaging/services/websocketService.js`

## Authentication
STOMP `CONNECT` requires the in-memory JWT access token in a **native header**:
```text
Authorization: Bearer <access_token>
```
- Tokens are **never** passed in URL query parameters or stored in `localStorage`/`sessionStorage`.
- `WebSocketAuthenticationInterceptor` validates signature, issuer, audience, `token_use=access`, account `ACTIVE` status, and email verification before assigning the authenticated `Principal`.
- Every `SUBSCRIBE` and `SEND` frame checks Principal validity and token expiration.
- `senderId` is always derived from `Principal` — never trusted from client payloads.

## Approved Subscription Destinations (Private User Queues Only)

| Destination | Purpose |
| --- | --- |
| `/user/queue/messages` | Real-time persisted chat messages |
| `/user/queue/message-ack` | Server persistence acknowledgement to sender |
| `/user/queue/receipts` | Monotonic delivery / read sequence updates |
| `/user/queue/typing` | Transient typing start/stop indicators |
| `/user/queue/presence` | Online/offline status for authorized conversation peers |
| `/user/queue/conversations` | Updated conversation summaries & unread counts |
| `/user/queue/notifications` | Privacy-safe new-message alerts (omits message text) |
| `/user/queue/notification-updates` | Persistent notification events (`NOTIFICATION_CREATED`, `UPDATED`, `READ`, `ALL_NOTIFICATIONS_READ`, `DELETED`, `UNREAD_COUNT_UPDATED`) |
| `/user/queue/task-updates` | Post-commit task/schedule/swap state sync (independent of mute settings) |
| `/user/queue/expense-updates` | Post-commit expense/settlement/balance sync (independent of mute settings) |
| `/user/queue/errors` | Validation/authorization errors tied to `clientMessageId` |

Unauthorized subscriptions and raw broker destinations are rejected.

### `/user/queue/task-updates` Payload
```json
{
  "eventType": "TASK_CREATED | TASK_UPDATED | TASK_COMPLETED | TASK_REOPENED | TASK_CLAIMED | TASK_REASSIGNED | TASK_DELETED | TASKS_GENERATED | SCHEDULE_UPDATED | SWAP_REQUESTED | SWAP_ACCEPTED | SWAP_REJECTED | SWAP_CANCELLED | MEMBER_DEPARTED",
  "householdId": "<uuid>",
  "taskId": "<uuid|null>",
  "timestamp": "<iso-8601>"
}
```

### `/user/queue/expense-updates` Payload
```json
{
  "eventType": "EXPENSE_CREATED | EXPENSE_UPDATED | EXPENSE_REVERSED | EXPENSE_CONFIRMED | EXPENSE_REJECTED | SETTLEMENT_CREATED | SETTLEMENT_CONFIRMED | SETTLEMENT_REJECTED | SETTLEMENT_CANCELLED | SETTLEMENT_CORRECTED",
  "householdId": "<uuid>",
  "referenceId": "<uuid>",
  "timestamp": "<iso-8601>"
}
```

## Approved Send Destinations
- `/app/chat.send` — `{ conversationId, clientMessageId, content }`
- `/app/chat.read` — `{ conversationId, messageSequence }`
- `/app/chat.delivered` — `{ conversationId, messageSequence }`
- `/app/chat.typing` — `{ conversationId }`
- `/app/chat.stop-typing` — `{ conversationId }`

## Personalised Dashboard Integration
The Dashboard creates **zero** extra WebSocket connections or subscriptions. It attaches debounced listeners (`260ms`) to the single shared client:

| Existing Queue | Dashboard Sections Refreshed |
| --- | --- |
| `/user/queue/expense-updates` | Financial Overview, Needs Your Attention, Daily Summary |
| `/user/queue/task-updates` | Weekly Planner, Needs Your Attention, Daily Summary |
| `/user/queue/conversations` | Needs Your Attention, Daily Summary |
| `/user/queue/notifications` | Needs Your Attention, Daily Summary |
| Status `restored` | Full targeted REST recovery of active sections |

## Ordering, Idempotency & Lifecycle Hardening
- `UNIQUE(sender_id, client_message_id)` guarantees idempotent message retries.
- `PESSIMISTIC_WRITE` row locks on `conversations` guarantee gap-free monotonic `message_sequence`.
- STOMP events are published strictly inside `TransactionSynchronization.afterCommit()`.
- Exponential backoff reconnection with jitter (`1s → 2s → 4s → ... → 30s`), automatic session restoration via `POST /api/v1/auth/session` on token expiry, and missed-message catch-up via `afterSequence`.
- `websocketService.js` checks `client.webSocket.readyState === WebSocket.OPEN` before sending `UNSUBSCRIBE`/`SEND`/`DISCONNECT`, passing `{ force: true }` to `deactivate()` when closing/closed.

## Single-Instance Broker Limitations
Spring's in-memory simple broker (`enableSimpleBroker("/queue")`) runs inside a single JVM node. Horizontal multi-node deployments can replace it with `enableStompBrokerRelay` backed by RabbitMQ/ActiveMQ and Redis presence tracking.
