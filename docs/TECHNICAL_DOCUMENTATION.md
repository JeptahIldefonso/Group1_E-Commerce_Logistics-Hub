# Order & Shipping Manager (Logistics Hub)
**Group 1 · BSIS 2nd Year · Data Structures and Algorithms · Final Laboratory Project**  
*Technical Documentation and User Guide*

**Domain:** E-Commerce Fulfillment and Logistics. Built with **Java 17** and **Swing**. No outside libraries and no `java.util` collections.

This document explains what our app does, the full stack we used, how each module's data structure and algorithm works, what every button and table does in plain English, and our summarized programming methods and defense notes.

---

## 1. What the app does

Logistics Hub is a desktop program for the back room of an online store—the place where orders get packed and sent out, like the warehouse of a Shopee or Lazada seller. It works offline. You double-click one JAR file and it opens. Every change saves safely to a local file (`~/.logistics-hub/logistics-data.txt`) using atomic `.tmp` writes, rolling `.bak` backups, and checksum verification, and you can use **Reset Sample Data** in the sidebar to start cleanly from the default sample data anytime.

A warehouse worker has four daily jobs, and the app has one screen for each:

1. **Products.** The list of everything the store sells, with a product code, a name, a price in pesos (`₱`), and the stock left. You can search for an item by code or name, sort by stock level, add a new item, or delete one that is no longer sold.
2. **Orders.** Customer orders wait in line, first come first served. The worker checks the stock, ships the order at the front, or cancels it, and the stock count stays correct either way.
3. **Restock.** When a supplier delivers more items, the worker records it here. If someone typed the wrong number, **Undo Last Restock** fixes it, unless some of those items have already been shipped.
4. **Shipments.** The packages that have been sent out. They can be sorted by weight or by delivery speed, or by clicking the column headers.

There is a reason for splitting it this way. Each screen shows one of the data structures our subject asks for: **Orders** is the queue, **Restock** is the stack, **Products** is the binary search tree, and **Shipments** is the array with the sorting algorithms.

### The rules we followed
- **Java 17 only.** We compile with `javac --release 17` into one runnable file, `LogisticsHub.jar` (53 class files).
- **No outside libraries and no Java collections.** Under [`FINAL-Project-Guide (1).pdf`](guidelines/FINAL-Project-Guide%20(1).pdf), none of these appear anywhere in our `src` folder: `ArrayList`, `LinkedList`, `Queue`, `Stack`, `HashMap`, `Arrays.sort`, `Comparator`, `java.time`, `java.text`, or any look-and-feel JAR. We wrote our own versions of what we needed.
- **Every table uses `AbstractTableModel`** and its cells cannot be edited (`isCellEditable` returns `false`). We did not use `DefaultTableModel` or `TableRowSorter`. Clicking a column header to sort is handled by our own mouse listeners.

---

## 2. Full Stack Used & How the Program Is Organized

### 2.1 Full Stack Used (Plain English)
This project runs completely offline as a single desktop app with **no external frameworks, no database server, and zero `java.util.*` collections**.

| Layer | Technology / Custom Tooling | Plain-English Role |
| :--- | :--- | :--- |
| **Desktop UI (Frontend)** | **Java 17 LTS + Java Swing + Java 2D** | Builds the window, left navigation sidebar, tabs, pop-up forms, vector icons, and non-editable tables (`AbstractTableModel`). |
| **Business Brain (Service)** | **`FulfillmentService` + `OpResult`** | Sits between the screen and the data. Every button asks the service first so invalid orders, negative stock, or unsafe undos are blocked. |
| **Core Data & Sorting** | **Hand-built arrays, pointers, QuickSort & InsertionSort** | Custom `OrderQueue`, `RestockStack`, `InventoryBST`, and `FreightPackageArray` written from scratch (`com.group1.logistics.datastructures` and `.sorting`). |
| **Local Storage (Database)** | **`FulfillmentStorage` -> `~/.logistics-hub/logistics-data.txt`** | Saves all data automatically into a plain UTF-8 text file after every change, protected by temporary `.tmp` writes, `fsync`, `.bak` backups, and FNV-1a checksums. |
| **Testing & Packaging** | **Standalone `javac --release 17` + 6 Java checks** | Zero-JUnit self-checking test programs (`-ea` assertions) compiled into one executable `LogisticsHub.jar` and `run.bat`. |

### 2.2 Project Code Layout (`31` Source Files + `6` Test Programs)

| Part | Package | Plain-English Purpose |
| :--- | :--- | :--- |
| **Launcher** | `com.group1.logistics` | `Main` sets the desktop theme and opens the main window safely on Swing's UI thread with local auto-save turned on. |
| **Screens** | `com.group1.logistics.ui` | `MainFrame`, `SidebarPanel`, `UiTheme`, 4 module panels, 4 table models, and 3 pop-up forms. Never alters data pointers directly. |
| **Service & Save** | `com.group1.logistics.service` | `FulfillmentService`, `FulfillmentStorage`, and `OpResult`. Enforces rules `BR-01`–`BR-09`, tracks queued stock reservations, and writes safe backups. |
| **Data Structures** | `com.group1.logistics.datastructures` | `OrderQueue`, `RestockStack`, `InventoryBST`, `SKUNode`, and `FreightPackageArray`. |
| **Sorting** | `com.group1.logistics.sorting` | `SortCriteria`, `PackageCriteria`, `QuickSort`, and `InsertionSort`. |
| **Models** | `com.group1.logistics.models` | `Product`, `Order`, `RestockAction`, and `FreightPackage`. Refuses negative stock, bad weights, zero IDs, or out-of-range priorities. |

### 2.3 What the App Starts With
Loaded by `FulfillmentService.loadDefaultSeedData()` on a clean start or after **Reset Sample Data**:
- **14 products:** Inserted in balanced order (`500, 300, 700, 200...`) so the tree starts at **height 4**.
- **0 orders:** The queue begins empty; your first placed order becomes **`#1001`**.
- **2 restock entries:** Product `300` (`+20` units) and Product `500` (`+15` units).
- **0 shipments:** Starts empty until a real order is shipped (the first shipped parcel becomes **`PKG-501`** for order **`#1001`**).

---

## 3. Data Structures & Algorithms Used Per Module

| Module | Data Structure Used | Algorithm / Behavior | Main Speed |
| :--- | :--- | :--- | :--- |
| **Orders** | **`OrderQueue`** — circular array of 20 trays | Wrap-around pointers `(index + 1) % 20`; ships front (`FIFO`) without shifting items left. | `O(1)` enqueue, dequeue, peek |
| **Restock** | **`RestockStack`** — LIFO array of 20 slips | Reads/pops newest slip from `top`; rolls back by subtraction unless units shipped. | `O(1)` push, pop, peek |
| **Products** | **`InventoryBST` + `SKUNode`** — binary tree + view cache | Sorted by SKU (`left < root < right`), 3-case delete, plus view-only InsertionSort by **In Stock**. | `O(log n)` balanced lookup; `O(n)` sorted list |
| **Shipments** | **`FreightPackageArray`** — resizable `2x` array | Doubles capacity via `System.arraycopy`; sorted using Hoare `QuickSort` or stable `InsertionSort`. | `O(n log n)` QuickSort; `O(n^2)` stable InsertionSort |

### How Each Module Works in Simple Terms
- **Orders (`OrderQueue`):** Imagine 20 trays in a circle. New orders land at `rear`; shipping picks from `front` and steps `front = (front + 1) % 20` instead of sliding 19 orders forward.
- **Restock (`RestockStack`):** Like a stack of paper receipts on a desk. The latest restock sits on top (`index 0` on screen) and is the only one **Undo Last Restock** can take off.
- **Products (`InventoryBST`):** Each item sits in a tree sorted by **Product Code** so numeric search goes left/right instead of reading everything, and in-order traversal prints rows sorted by code. When you sort **Products** by **In Stock**, only the table display array re-orders — the BST stays untouched.
- **Shipments (`FreightPackageArray` + Custom Sorters):** Starts with 16 slots and doubles automatically when full.
  - **QuickSort** handles decimals (**Weight**) and IDs (**Package No.**) using a median-of-three pivot and smaller-half recursion.
  - **InsertionSort** handles grouped values (**Delivery Speed** and **Deliver To**) and never swaps equal ties, so equal speeds stay in the exact order they shipped.

---

## 4. Programming Methods, Rules & Smart Tricks (Short & Summarized)

| Technique / Trick | Short Plain-English Summary | Why It Matters |
| :--- | :--- | :--- |
| **Circular Modulo `(i + 1) % 20`** | Wraps queue indexes back to tray `0` after tray `19`. | Keeps enqueue/dequeue `O(1)` with zero array shifting. |
| **Live Stock Reservation** | Computes `available = max(0, shelf - queuedQty)`. | Prevents two orders from claiming the same last item (`BR-02`). |
| **Peek -> Validate -> Commit** | Checks product, stock, and weight before dequeuing (`BR-03`). | Bad weight or low stock never drops a customer's waiting order. |
| **Subtraction Undo (`BR-06`)** | Subtracts `quantityAdded` instead of restoring old snapshots. | Keeps shipped deductions safe and blocks impossible rollbacks. |
| **Dummy Flag on BST Delete** | Case 3 successor removal uses a dummy flag so `size` decrements once. | Prevents the product counter from dropping by `2` for `1` delete. |
| **Hoare + Smaller-Half Recursion** | Picks median-of-3 pivot, recurses on smaller side, loops on larger. | Stops `StackOverflowError` even on `50,000` equal weights. |
| **Strict `>` / `<` Stability** | InsertionSort shifts only on strict inequality. | Preserves ship order / Product Code order when values tie. |
| **View-Only Stock Sort + Lookup** | Sorts parallel display arrays for **Products** without touching BST; falls back from binary search to scan while stock-sorted. | Clicking **Search** or **Delete** still highlights the exact row when sorted by stock. |
| **Single-Submit Lock + Selection Keep** | Disables modal submit buttons mid-submit and keeps your selected dropdown item if validation warns. | Stops accidental double-clicks from double-submitting orders. |
| **In-Place Clear on Reset** | `resetToDefaultSeedData()` calls `.clear()` on existing collections instead of `new`. | Open screen tables immediately update after clicking **Reset Sample Data**. |
| **250 ms Debounce + Row Cache** | Waits `250 ms` after your last keystroke and pre-formats peso strings & lowercase names once per refresh. | Searching and scrolling stay fast and smooth. |
| **Atomic `.tmp` + `fsync` + `.bak` + Pre-Order** | Saves via `.tmp` + checksum before swapping main save file, writing BST in `preOrder()`. | Never leaves half-written files on crash and preserves BST height `4` across restarts. |

### Business Rules Summary (`BR-01` to `BR-09`)
- **`BR-01` Unique Code:** Positive product codes only; duplicate SKU IDs are rejected.
- **`BR-02` Valid Order:** Product must exist, qty >= 1 within unreserved available stock, non-empty customer/hub (no `|`), speed priority `1`–`5`.
- **`BR-03` Peek-Validate-Commit:** Dispatch validates everything before popping the order queue.
- **`BR-04` Non-Negative Stock:** Real shelf stock can never drop below `0`.
- **`BR-05` Atomic Restock:** Product must exist and restock stack cannot be full (`20`).
- **`BR-06` Safe Undo:** Subtracts added units only if current stock >= added units; otherwise blocks undo.
- **`BR-07` Safe Delete:** Confirms first and repairs tree with Leaf / 1-Child / 2-Child In-Order Successor logic.
- **`BR-08` Valid Parcel Weight:** Dispatches accept `0.01–1000.00 kg` in service (`0.01–50.00 kg` in the dispatch pop-up).
- **`BR-09` Isolated Sorting:** Sorting packages only re-orders `FreightPackageArray` (never BST, queue, or stack).

---

## 5. Monochrome Architecture & Logic Diagrams

*(Rendered strictly in grayscale/monochrome; full print-ready monochrome vector diagrams appear in `LogisticsHub-Documentation.pdf`.)*

```mermaid
%%{init: {'theme': 'neutral'}}%%
classDiagram
    direction TB
    MainFrame --> FulfillmentService
    FulfillmentService *-- OrderQueue
    FulfillmentService *-- RestockStack
    FulfillmentService *-- InventoryBST
    FulfillmentService *-- FreightPackageArray
    FulfillmentService ..> QuickSort
    FulfillmentService ..> InsertionSort
    InventoryBST *-- SKUNode
```

```mermaid
%%{init: {'theme': 'neutral'}}%%
flowchart TD
    S([Click Ship Next Order]) --> E{Queue empty?}
    E -->|Yes| ERR[Stop and show queue empty]
    E -->|No| P[Peek front order and lookup SKU in BST]
    P --> V{Stock >= qty and weight valid?}
    V -->|No| FAIL[Return OpResult.err and keep order in queue]
    V -->|Yes| OK[Deduct stock, dequeue order, add package, auto-save]
```

```mermaid
%%{init: {'theme': 'neutral'}}%%
flowchart TD
    Q([QuickSort low, high]) --> QC{low < high?}
    QC -->|No| QE[Return]
    QC -->|Yes| QP[Median-of-3 pivot + Hoare partition at p]
    QP --> QT{Left smaller than right?}
    QT -->|Yes| QL[Recurse left; set low = p + 1] --> QC
    QT -->|No| QR[Recurse right; set high = p] --> QC

    I([InsertionSort i = 1..count-1]) --> K[key = arr i ; j = i - 1]
    K --> C{j >= 0 and strict inversion vs key?}
    C -->|Yes| SH[arr j+1 = arr j ; j--] --> C
    C -->|No: ties stay in arrival order| PL[Place key at arr j+1]
```

---

## 6. Plain-English User Guide: What Every Button Does & What Every Table Shows

*(Launch via `LogisticsHub.jar` or `run.bat`. Switch screens anytime from the left sidebar or `Ctrl+1`..`Ctrl+4`.)*

### Sidebar Controls (Always Visible on Left)
- **`Orders` (`Ctrl+1`) / `Products` (`Ctrl+2`) / `Restock` (`Ctrl+3`) / `Shipments` (`Ctrl+4`):** Opens that module and displays its live item badge count.
- **`Technical details` checkbox:** Turns internal developer labels on/off (`BST Height & Size`, `Seq #` columns, and active sorter names).
- **`Reset Sample Data` button:** Asks for confirmation, wipes current data back to the 14 default items (`0` orders, `0` shipments, `2` restocks), and keeps your previous data in `logistics-data.txt.bak`.

### 6.1 Products (`Ctrl+2`)
**What every button & control does:**
- **`All` / `In Stock` / `Low / Out` badges:** Read-only counters showing total products, healthy items (`> 20` available), and low/out items (`0–20` available).
- **Search Box + `Search` (`Enter` searches, `Esc` clears):** Highlights the matching row by numeric **Product Code** (via BST) or text inside **Product Name**.
- **`Refresh`:** Recomputes live available stock (`shelf - waiting orders`) and updates all counters.
- **`Add Product`:** Opens the **Add New Product** pop-up; inside it, **`Add Product`** registers a new unique item, and **`Cancel`** / **`×`** closes without saving.
- **`Delete`:** Removes the highlighted table row after confirmation (`Yes` deletes it cleanly from the tree).
- **`By Code` / `Stock: Low to High` / `Stock: High to Low` (plus clicking `Product Code`, `In Stock`, or `Status` column headers):** Switches row ordering between default Product Code ascending, fewest available stock first (out-of-stock at top), or highest stock first.

**What the Products table shows:**
- **`Product Code`**: Unique SKU number (`150`–`800`+).
- **`Product Name`**: Product title.
- **`Price`**: Selling price in Philippine Pesos (`₱`).
- **`In Stock`**: Live *available* stock (`shelf stock - queued orders`).
- **`Status`**: **`In Stock`** (`> 20`), **`Low Stock`** (`1–20`), or **`Out of Stock`** (`0`).

### 6.2 Orders (`Ctrl+1`)
**What every button does:**
- **`Place Order`:** Opens the **Place New Order** pop-up; inside it, **`Place Order`** validates the customer, live unreserved stock, destination hub, and delivery speed (`Express (fastest)`, `Standard`, `Economy (slowest)`), then adds the order to the back of the queue. **`Cancel`** / **`×`** closes without ordering.
- **`Ship Next Order`:** Validates only the top **`NEXT`** row (`#1` in line), asks for parcel weight (`0.01–50.00 kg`) — **`OK`** deducts shelf stock and creates a shipment package, while **`Cancel`** leaves the order untouched.
- **`Cancel Next`:** Asks confirmation, removes the **`NEXT`** front order from the queue, and immediately frees its reserved stock back to **Products**.

**What the Orders table shows:**
- **`#`**: Queue position (`NEXT` is row 0 ready to ship; `2`, `3`... follow in arrival order).
- **`Order No.`**: Order ID (`#1001`, `#1002`...).
- **`Customer Name`**: Recipient name.
- **`Product`**: Item ordered (shows `SKU #...` if deleted from catalog).
- **`Qty`**: Quantity ordered.
- **`Deliver To`**: Selected warehouse hub (`Manila Central Hub`, `Quezon City Hub`, or `Makati Logistics Hub`).
- **`Priority`**: Delivery speed tier (`Express (fastest)`, `Priority`, `Standard`, `Economy (slowest)`, or `Bulk Saver`).

### 6.3 Restock (`Ctrl+3`)
**What every button does:**
- **`Add Stock`:** Opens the **Restock Inventory** pop-up; inside it, **`Add Stock`** adds the entered units to the chosen product's shelf stock and pushes a slip onto the top of the stack. **`Cancel`** / **`×`** closes without changing stock.
- **`Undo Last Restock`:** Asks confirmation, pops row 0 (the latest restock), and subtracts those units — or blocks rollback (`BR-06`) if any of those units were already shipped.

**What the Restock table shows:**
- **`Restock #`**: Auto-incremented action ID (`Restock #1`, `Restock #2`...).
- **`Product`**: Product restocked.
- **`Quantity Added`**: Units added (`+20 units`, `+15 units`...).
- **`Order of Entry`**: Position `1`, `2`... from newest to oldest (or `Seq #` when **Technical details** is checked).

### 6.4 Shipments (`Ctrl+4`)
**What every button does:**
- **`Sort by Weight`:** Re-orders dispatched parcels by weight using `QuickSort`.
- **`Sort by Delivery Speed`:** Re-orders parcels by urgency tier using stable `InsertionSort`.
- **`Lightest First` / `Heaviest First` (or `Fastest First` / `Slowest First`, `Ascending` / `Descending`):** Flips the sort direction for the active sort mode.
- **Column Headers (`Package No.`, `Deliver To`, `Weight`, `Delivery Speed`):** Clicking any of those column headers immediately sorts the table by that column.

**What the Shipments table shows:**
- **`Package No.`**: Generated parcel ID (`PKG-501`, `PKG-502`...).
- **`Order No.`**: Fulfilled customer order number (`#1001`...).
- **`Deliver To`**: Destination warehouse hub.
- **`Weight`**: Parcel shipping weight in `kg` (`12.50 kg`).
- **`Delivery Speed`**: Delivery urgency (`Express (fastest)`, `Standard`, `Economy (slowest)`, etc.).
- **`Shipped #`**: Dispatch order row number `1, 2, 3...` (or `Seq #` when **Technical details** is checked).

---

## 7. Testing Summary & Quick Defense Plan

- **6 Self-Checking Java Test Suites (`java -ea`):** `LinearADTTest`, `BSTTest`, `SortTest`, `ServiceTest`, `FullSystemCheckupTest`, and `UltimatePerformanceTest`.
- **Compliance Verified:** Zero `java.util.*`, `java.time.*`, `java.text.*`, `DefaultTableModel`, `TableRowSorter`, or external JARs inside `src/`.

| Defense Part | Who Presents | What to Show |
| :--- | :--- | :--- |
| **Intro & Stack** | UI/UX & Integration Lead | Open `LogisticsHub.jar`; explain the 4 screens, offline text persistence, and why UI talks only to `FulfillmentService`. |
| **Products & Tree** | Hierarchical BST Dev | Toggle **Technical details** (`BST Height: 4 \| Size: 14`), sort by **Stock: Low to High**, search by code/name, and explain 3-case delete. |
| **Orders & Restock** | Linear ADT Dev | Place & ship `#1001`, show live stock reservation, restock an item, and demonstrate safe subtraction undo (`BR-06`). |
| **Shipments & Sorts** | Sorting Engine Dev | Sort by **Weight** (`QuickSort`) and **Delivery Speed** (`InsertionSort`), flip direction, and explain why each algorithm fits. |
| **Rules & Q&A** | QA & Docs Lead | Point to `BR-01`–`BR-09`, the monochrome diagrams, and live `-ea` test results. |
