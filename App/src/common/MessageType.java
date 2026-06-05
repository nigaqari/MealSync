package common;

/**
 * Stage 9 – Distributed Communication Message Types.
 * All message type names match the specification exactly.
 *
 * Connection:
 *   LOGIN           – Node registers/connects to the central server.
 *   HEARTBEAT       – Periodic liveness ping sent by every node every 3 s.
 *   DISCONNECT      – Node is going offline intentionally.
 *
 * Ordering Flow (spec-named):
 *   ORDER_REQUEST   – Customer sends an order to the server.
 *   ORDER_ACCEPT    – Server confirms driver has successfully claimed the order.
 *   ORDER_READY     – Server notifies customer their food is ready for pickup.
 *   DRIVER_ASSIGNED – Server notifies customer that a driver has been assigned.
 *   DELIVERED       – Server notifies customer that delivery is complete.
 *
 * Internal / Transport Types (server-side routing helpers):
 *   RESTAURANT_LIST         – Server pushes available restaurant list to customers.
 *   ORDER_ASSIGNED_RESTAURANT – Server assigns an order to a specific restaurant.
 *   ORDER_STATUS_UPDATE     – Generic status update (used between server/restaurant/driver).
 *   DRIVER_BROADCAST        – Server broadcasts a ready order to all available drivers.
 *   DRIVER_ACCEPT           – Driver sends an intent to claim an order.
 *   DRIVER_ACCEPT_FAILED    – Server rejects a driver claim (race condition loser).
 *   ADMIN_STATS_UPDATE      – Server pushes live statistics to the admin dashboard.
 */
public enum MessageType {

    // ── Stage 9 Spec-Named Types ──────────────────────────────────────────────
    LOGIN,
    HEARTBEAT,
    DISCONNECT,

    ORDER_REQUEST,
    ORDER_ACCEPT,
    ORDER_READY,
    DRIVER_ASSIGNED,
    DELIVERED,

    // ── Internal / Transport Types ────────────────────────────────────────────
    RESTAURANT_LIST,
    ORDER_ASSIGNED_RESTAURANT,
    ORDER_STATUS_UPDATE,
    DRIVER_BROADCAST,
    DRIVER_ACCEPT,
    DRIVER_ACCEPT_FAILED,
    ADMIN_STATS_UPDATE,
    ORDER_HISTORY
}
