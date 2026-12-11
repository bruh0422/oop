# Cinema Hall Booking & Management System — Project Guide (CSE391 OOP)

本文件為 **Cinema Hall Booking & Management System（電影院廳訂票與管理系統）** 的最新版架構與課程對應指南，涵蓋所有最新功能（**多分院雙層 Tab（Taipei / Kaohsiung / `+ Add Branch`）、場次編輯 `updateShow`、影廳新增與編輯 `addHall` / `updateHall`、多型付款與退款系統 `PaymentMethod`**），協助團隊理解系統設計、準備 6 人 15 分鐘專題簡報及撰寫期末書面報告。

---

## 1. 系統架構與 UML Class Diagrams

為了避免把所有框架介面（例如 `Serializable`）與例外都塞在同一張圖導致線條交叉混亂，下方將 UML 拆為兩張清爽圖表：
- **圖 1.1**：系統核心領域與服務架構圖（直接用於簡報說明 OOP 架構）
- **圖 1.2**：啟動流程、序列化持久化與例外相依圖

### 1.1 核心領域與服務架構圖（Core Domain & Service UML）

> **註記**：`CinemaSystem`、`model.*` 所有實體與 `payment.PaymentMethod` 均實作／繼承 `java.io.Serializable`（詳見圖 1.2）。

```mermaid
classDiagram
    direction TB

    namespace ui {
        class CinemaGUI {
            -branchTabbedPane : JTabbedPane
            +CinemaGUI()
            +addBranch(String, CinemaHallService, String) void
            +selectBranch(int) void
        }

        class CinemaBranchPanel {
            -branchName : String
            -service : CinemaHallService
            -dataFilePath : String
            +CinemaBranchPanel(String, CinemaHallService, String)
        }
    }

    namespace service {
        class CinemaHallService {
            <<interface>>
            +getAvailableShows() List~Show~
            +searchShows(String keyword) List~Show~
            +getMovies() List~Movie~
            +getHalls() List~CinemaHall~
            +getAllBookings() List~Booking~
            +previewTotalPrice(Customer, String, List~String~) double
            +bookTickets(Customer, String, List~String~) Booking
            +bookTickets(Customer, String, List~String~, PaymentMethod) Booking
            +cancelBooking(String, String) double
            +addMovie(String, String, int, double) Movie
            +addHall(String, int, int) CinemaHall
            +updateHall(String, String, int, int) CinemaHall
            +addShow(String, String, String) Show
            +updateShow(String, String, String, String) Show
            +removeShow(String) void
            +getTotalRevenue() double
        }

        class CinemaSystem {
            +DEFAULT_DATA_FILE : String$
            -movies : List~Movie~
            -halls : List~CinemaHall~
            -shows : List~Show~
            -bookings : List~Booking~
            +seedSampleData() void
        }
    }

    namespace model {
        class User {
            <<abstract>>
            -userId : String
            -name : String
            #User(String userId, String name)
            +getUserId() String
            +getName() String
            +getRole()* String
            +getDiscountRate()* double
        }

        class Customer {
            -vipMember : boolean
            +Customer(String, String, boolean)
            +isVipMember() boolean
            +getRole() String
            +getDiscountRate() double
        }

        class Admin {
            +Admin(String, String)
            +getRole() String
            +getDiscountRate() double
        }

        class Movie {
            -movieId : String
            -title : String
            -genre : String
            -durationMinutes : int
            -basePrice : double
        }

        class CinemaHall {
            -hallId : String
            -name : String
            -rows : int
            -cols : int
            +updateDetails(String, int, int) void
        }

        class Show {
            -showId : String
            -showTime : String
            -seats : Seat[][]
            +updateSchedule(Movie, CinemaHall, String) void
            +rebuildSeats() void
            +getSeat(String seatCode) Seat
            +getAvailableSeatCount() int
            +getTotalSeatCount() int
        }

        class Seat {
            <<abstract>>
            -seatCode : String
            -booked : boolean
            #Seat(String seatCode)
            +getSeatCode() String
            +isBooked() boolean
            +book() void
            +release() void
            +calculatePrice(double basePrice)* double
            +getSeatType()* String
        }

        class RegularSeat {
            +RegularSeat(String seatCode)
            +calculatePrice(double basePrice) double
            +getSeatType() String
        }

        class VipSeat {
            -PREMIUM_MULTIPLIER : double$
            +VipSeat(String seatCode)
            +calculatePrice(double basePrice) double
            +getSeatType() String
        }

        class Booking {
            +REFUND_RATE : double$
            -bookingId : String
            -totalPrice : double
            -paymentReceipt : String
            -cancelled : boolean
            -refundAmount : double
            -cancelReason : String
            -refundReceipt : String
            +getSeatCodesSummary() String
            +cancel(String reason) double
        }
    }

    namespace payment {
        class PaymentMethod {
            <<interface>>
            +getMethodName() String
            +pay(double amount) String
            +refund(double amount) String
        }

        class CashPayment {
            +getMethodName() String
            +pay(double) String
            +refund(double) String
        }

        class CreditCardPayment {
            -maskedCardNumber : String
            +getMethodName() String
            +pay(double) String
            +refund(double) String
        }

        class MobilePayment {
            -provider : String
            -accountId : String
            +getMethodName() String
            +pay(double) String
            +refund(double) String
        }
    }

    CinemaGUI "1" *-- "0..*" CinemaBranchPanel : hosts branch tabs
    CinemaBranchPanel --> CinemaHallService : uses
    CinemaBranchPanel ..> PaymentMethod : creates
    CinemaHallService <|.. CinemaSystem : implements

    CinemaSystem "1" o-- "0..*" Movie : manages
    CinemaSystem "1" o-- "0..*" CinemaHall : manages
    CinemaSystem "1" o-- "0..*" Show : manages
    CinemaSystem "1" o-- "0..*" Booking : manages

    User <|-- Customer : extends
    User <|-- Admin : extends
    Seat <|-- RegularSeat : extends
    Seat <|-- VipSeat : extends
    PaymentMethod <|.. CashPayment : implements
    PaymentMethod <|.. CreditCardPayment : implements
    PaymentMethod <|.. MobilePayment : implements

    Show "1" *-- "1..*" Seat : composes Seat[][]
    Show "0..*" --> "1" Movie : screens
    Show "0..*" --> "1" CinemaHall : hosted in

    Booking "0..*" o-- "1..*" Seat : reserves
    Booking "0..*" --> "1" Customer : placed by
    Booking "0..*" --> "1" Show : belongs to
    Booking "0..*" --> "1" PaymentMethod : paid via
```

### 1.2 啟動流程、序列化持久化與例外相依圖（Entry, Persistence & Exceptions）

```mermaid
classDiagram
    direction LR

    class Main {
        +main(String[] args)$ void
    }

    class CinemaGUI
    class CinemaBranchPanel
    class CinemaSystem

    class DataStorage {
        +save(CinemaSystem, String)$ void
        +load(String)$ CinemaSystem
    }

    class Serializable {
        <<interface>>
    }

    class PaymentMethod {
        <<interface>>
    }

    class User {
        <<abstract>>
    }

    class Seat {
        <<abstract>>
    }

    class Movie
    class CinemaHall
    class Show
    class Booking

    class Exception

    class BookingException {
        +BookingException(String message)
    }

    class SeatUnavailableException {
        +SeatUnavailableException(String message)
    }

    Main ..> DataStorage : startup load
    Main ..> CinemaSystem : creates / seeds branches
    Main ..> CinemaGUI : launches
    CinemaGUI ..> CinemaSystem : creates new branch
    CinemaGUI ..> DataStorage : loads new branch
    CinemaBranchPanel ..> DataStorage : save / load
    DataStorage ..> CinemaSystem : serializes

    Exception <|-- BookingException : extends
    Exception <|-- SeatUnavailableException : extends
    CinemaSystem ..> BookingException : throws
    CinemaSystem ..> SeatUnavailableException : throws
    Booking ..> BookingException : throws
    PaymentMethod ..> BookingException : throws
    Seat ..> SeatUnavailableException : throws

    Serializable <|.. CinemaSystem : implements
    Serializable <|.. User : implements
    Serializable <|.. Seat : implements
    Serializable <|.. Movie : implements
    Serializable <|.. CinemaHall : implements
    Serializable <|.. Show : implements
    Serializable <|.. Booking : implements
    Serializable <|-- PaymentMethod : extends
```

---

## 2. 核心流程 Sequence Diagrams

### 2.1 Ticket Booking Workflow（訂票與多型付款流程）

訂票流程展示系統如何先執行**原子性座位預檢**（Atomic Pre-check），結合 `Seat.calculatePrice()` 與 `Customer.getDiscountRate()` 計算總額，再透過 `PaymentMethod.pay()` 完成扣款，最後鎖定座位並產生訂單與付款收據。

```mermaid
sequenceDiagram
    actor User as Customer (GUI)
    participant GUI as CinemaBranchPanel
    participant Service as CinemaSystem
    participant Show as Show
    participant Seat as Seat (Regular / Vip)
    participant Customer as Customer
    participant Pay as PaymentMethod
    participant Booking as Booking

    User->>GUI: 選取場次、座位、輸入顧客姓名/VIP、選擇付款方式，點擊 Book
    GUI->>Customer: new Customer(userId, name, vipMember)
    GUI->>Pay: 建立 CashPayment / CreditCardPayment / MobilePayment
    GUI->>Service: bookTickets(customer, showId, seatCodes, paymentMethod)

    Service->>Service: 驗證 paymentMethod、customer、seatCodes 非空且無重複
    Service->>Show: 依 showId 尋找 Show
    alt 找不到場次
        Service-->>GUI: throw BookingException
    end

    loop 第一階段：原子性預檢所有座位
        Service->>Show: getSeat(code)
        Show-->>Service: Seat (or null)
        alt 座位不存在
            Service-->>GUI: throw BookingException
        else 座位已售出 (seat.isBooked() == true)
            Service-->>GUI: throw SeatUnavailableException
        end
    end

    loop 計算多型票價加總
        Service->>Seat: calculatePrice(movie.getBasePrice())
        Seat-->>Service: RegularSeat(1.0x) / VipSeat(1.5x)
    end

    Service->>Customer: getDiscountRate()
    Customer-->>Service: 0.10 (VIP) 或 0.0 (Regular)
    Service->>Service: totalPrice = sum * (1.0 - discountRate)

    Service->>Pay: pay(totalPrice)
    Pay-->>Service: paymentReceipt (金額錯誤則拋 BookingException)

    loop 第二階段：鎖定所有座位
        Service->>Seat: book()
    end

    Service->>Booking: new Booking(..., totalPrice, paymentMethod, paymentReceipt)
    Service-->>GUI: return Booking
    GUI-->>User: 顯示訂票成功與付款收據，並刷新座位圖與訂單表格
```

### 2.2 Cancellation Workflow（退票、80% 退款與釋放座位）

退票流程展示 `Booking.cancel(reason)` 如何檢查是否重複退票、釋放所有關聯座位、依 `REFUND_RATE = 0.80` 計算退款金額，並透過 `PaymentMethod.refund()` 產生對應管道的退款憑證。

```mermaid
sequenceDiagram
    actor User as Customer (GUI)
    participant GUI as CinemaBranchPanel
    participant Service as CinemaSystem
    participant Booking as Booking
    participant Seat as Seat
    participant Pay as PaymentMethod

    User->>GUI: 選擇訂單、輸入選填退票原因，點擊 Cancel Selected Booking
    GUI->>Service: cancelBooking(bookingId, reason)
    Service->>Service: 依 bookingId 尋找對應 Booking

    alt 找不到訂單
        Service-->>GUI: throw BookingException
    end

    Service->>Booking: cancel(reason)
    alt 該筆訂單已取消 (cancelled == true)
        Booking-->>Service: throw BookingException
        Service-->>GUI: throw BookingException
    else 尚未取消
        loop 釋放該筆訂單所有座位
            Booking->>Seat: release()
        end
        Booking->>Booking: cancelled = true
        Booking->>Booking: refundAmount = totalPrice * REFUND_RATE (0.80)
        Booking->>Booking: 設定 cancelReason (若空白則為 "No reason provided")
        Booking->>Pay: refund(refundAmount)
        Pay-->>Booking: refundReceipt
        Booking-->>Service: return refundAmount
        Service-->>GUI: return refundAmount
        GUI-->>User: 顯示退款金額與原管道退款訊息，並更新座位圖與營收
    end
```

---

## 3. CSE391 Course Concept Mapping Table（課程概念對應表）

下表對齊課程投影片（Topics 1–6 與 `XXXX.pdf`）之實際章節順序與核心觀念：

| 課程章節 (CSE391 Topic) | 核心 OOP 概念 | 專案對應類別 / 介面 / 方法 | 設計說明 |
| :--- | :--- | :--- | :--- |
| **Topic 1: Introduction to OOP** | 封裝 (`private`)、繼承 (`extends`)、多型與 Overloading | `User` -> `Customer`, `Admin`<br>`Seat` -> `RegularSeat`, `VipSeat`<br>`CreditCardPayment.maskedCardNumber` | 全部屬性設為 `private`；`CreditCardPayment` 只保存遮罩後 4 碼；`bookTickets` 提供 3 參數與 4 參數版本（Method Overloading）；`calculatePrice` 與 `getDiscountRate` 展現執行期多型。 |
| **Topic 2: Advanced OOP & Design Guidelines** | 介面 vs. 抽象類別、Minimum Public Interface、`static` 成員、一類多物件、防禦性複製、健壯建構子 | `CinemaHallService` vs. `CinemaSystem`<br>`PaymentMethod` vs. `Cash/CreditCard/MobilePayment`<br>`Booking.REFUND_RATE`, `Booking.getSeats()` | `CinemaHallService` 與 `PaymentMethod` 以介面定義最小契約並隱藏實作；`User` 與 `Seat` 用 `abstract class` 共用屬性與狀態邏輯；台北/高雄分院各為獨立 `CinemaSystem` 物件；`Booking` 複製座位清單並回傳不可變清單；所有建構子驗證無效輸入並拋出 `IllegalArgumentException`。 |
| **Topic 3: Mastering Inheritance & Composition** | `IS-A` 繼承、`Part-of` 組合 (`*--`)、`Has-a` 聚合 (`o--`)、`Uses-a` 關聯 (`-->`) | `Show` *-- `Seat[][]` (`rebuildSeats`)<br>`CinemaSystem` o-- `Movie`, `CinemaHall`, `Show`, `Booking`<br>`Booking` --> `Customer`, `Show`, `PaymentMethod` | `Show` 擁有專屬 `Seat[][]`（換廳或調整廳尺寸時即重建）；`Movie` 與 `CinemaHall` 由系統聚合管理並可被多個場次重複排片。 |
| **Topic 4: Exception Handling** | 自訂 Checked Exception、`try-catch-finally`、商業防呆決策 | `SeatUnavailableException`, `BookingException`<br>`DataStorage.save/load`<br>`CinemaSystem.removeShow/updateShow/updateHall` | 重複訂位拋出 `SeatUnavailableException`；違反商業規則（重複退票、有訂單時刪場次／換廳／改廳尺寸）拋出 `BookingException`；`DataStorage` 以明確的 `try-catch-finally` 關閉串流。 |
| **Topic 5: Creating Object Models with UML** | UML 類別圖／循序圖、基數 (Cardinality)、Optional Association | `Booking.cancelReason`, `Booking.refundReceipt`<br>UML 圖表中的 `1`, `0..*`, `1..*` | `cancelReason` 與 `refundReceipt` 在未退票前可為 `null`，程式使用時均做空值安全檢查。 |
| **Topic 6: Persistent Objects** | `Serializable` 標記介面、`ObjectOutputStream` / `ObjectInputStream` | `DataStorage.save`, `DataStorage.load`<br>`cinema_taipei.ser`, `cinema_kaohsiung.ser` (`DEFAULT_DATA_FILE` fallback) | 所有領域模型、`PaymentMethod` 與 `CinemaSystem` 皆實作序列化，各分院可獨立存檔至專屬 `.ser` 檔，重開程式完整還原場次、已訂座位、訂單與付款方式。 |
| **`XXXX.pdf` (Composition Lifecycle & UI)** | Composition 生命週期綁定、Swing GUI 整合 | `Show.updateSchedule`, `Show.rebuildSeats`<br>`ui.CinemaGUI` + `ui.CinemaBranchPanel` | `CinemaGUI` 提供外層分院 Tab（含 `+ Add Branch`），各分院透過 `CinemaBranchPanel` 依賴 `CinemaHallService` 介面，提供訂票、座位圖、付款、退票與後台維護（電影/影廳/場次與存讀檔）。 |

---

## 4. 15-Minute Presentation Outline（6 人分工建議，每人約 2.5 分鐘）

依照老師簡報規範（*Identify class and interfaces*、*UML diagram*、*entity dependencies*、*how to achieve specific feature*），建議 6 位組員每人認領一個核心類別家族或模組，先由組員 1 展示總覽 UML 圖，再由各組員說明「用途 + 為什麼這樣設計（`abstract` / `interface` / `Composition`）」：

1. **組員 1｜系統總覽 & `abstract class User`（`Customer`、`Admin`）**（約 2.5 分鐘）
   - 簡介系統目標、五大服務與圖 1.1 UML 總覽。
   - 解釋 `User` 為何用 `abstract class`（共用 `userId`、`name`，強制子類別實作 `getRole()` 與 VIP 9 折 `getDiscountRate()`）。
2. **組員 2｜`abstract class Seat`（`RegularSeat`、`VipSeat`）與多型計價**（約 2.5 分鐘）
   - 解釋 `Seat` 如何封裝座位狀態（`book()` / `release()`）並以 `calculatePrice(basePrice)` 達成 1.0× vs. 1.5× 多型計價，搭配實算範例（一般座 + VIP 座 + VIP 折扣）。
3. **組員 3｜`Show`、`Movie`、`CinemaHall`（Composition vs. Aggregation 與場次/影廳維護）**（約 2.5 分鐘）
   - 重點說明 `Show` 組合 `Seat[][]`（Topic 3 / `XXXX.pdf`）與 `CinemaSystem` 聚合 `Movie`/`CinemaHall` 的差異。
   - 展示新增/編輯影廳與編輯場次時的保護決策：有有效訂單時可改時間或廳名，但不可換廳或改廳尺寸。
4. **組員 4｜`Booking` & 自訂例外（`BookingException`、`SeatUnavailableException`）**（約 2.5 分鐘）
   - 搭配圖 2.1 / 2.2 循序圖，講解原子性訂票（Atomic Pre-check）、80% 退款計算、`cancelReason` Optional Association 與 Topic 4 自訂例外。
5. **組員 5｜雙介面設計：`interface CinemaHallService` & `interface PaymentMethod`**（約 2.5 分鐘）
   - 解釋為什麼 GUI 只依賴 `CinemaHallService`（Topic 2 隱藏實作與低耦合）。
   - 展示 `PaymentMethod` 一對多介面多型（`CashPayment`、`CreditCardPayment` 後四碼遮罩、`MobilePayment`）以及未來擴充新支付方式的彈性。
6. **組員 6｜`DataStorage`（Topic 6 序列化）、雙層 Tab 多分院 Demo & 測試總結**（約 2.5 分鐘）
   - 說明 `Serializable` 與 `try-catch-finally` 分院獨立存讀檔機制。
   - 點開 `run.bat` 現場操作雙層 Tab（切換 Taipei / Kaohsiung 分院與 `+ Add Branch` → 選位付款訂票 → 退票釋放座位 → 後台新增/編輯與 Save/Reload），最後展示 `CinemaSystemTest`（8/8 test groups）全數通過。

---

## 5. Assignment Report Structure（期末書面報告架構模板）

1. **Outline（大綱）**：專案動機、純 Java (JDK 25 / Swing / UTF-8) 開發環境與報告結構。
2. **Features（系統功能）**：
   - 顧客端：多分院切換（Taipei / Kaohsiung / `+ Add Branch`）、場次搜尋、互動式多色座位圖、VIP 折扣與多型付款（現金 / 信用卡 / 行動支付）、退票 80% 退款。
   - 管理端：新增電影、新增/編輯影廳、新增/編輯/移除場次（含有效訂單防呆）、各分院即時營收統計。
   - 系統端：分院獨立序列化存讀檔（`cinema_taipei.ser` / `cinema_kaohsiung.ser`）與例外防護提示。
3. **Methodology（開發方法與 OOP 原則）**：說明封裝、繼承、抽象類別與介面選用、多型、例外處理與序列化設計，並附上圖 2.1 與圖 2.2 循序圖。
4. **Architecture（系統架構與類別關係）**：附上圖 1.1 與圖 1.2 UML 圖，說明各套件職責與組合、聚合、關聯及基數（Cardinality）。
5. **Conclusion（結論與未來展望）**：總結專案成果、`CinemaSystemTest` 8 大測試驗證結果，以及未來延伸方向（例如 Topic 6 JDBC 資料庫或 Topic 7 Socket 多人連線訂票）。
6. **Individual Contributions（6 人分工表模板）**：

| 組員姓名 (Name) | 學號 (Student ID) | 負責類別／模組與工作項目 (Responsibilities) | 貢獻比例 (%) |
| :--- | :--- | :--- | :--- |
| Member 1 | `XXXXXXXX` | `User` / `Customer` / `Admin`、需求分析與系統總覽 | `XX%` |
| Member 2 | `XXXXXXXX` | `Seat` / `RegularSeat` / `VipSeat` 與多型計價邏輯 | `XX%` |
| Member 3 | `XXXXXXXX` | `Movie` / `CinemaHall` / `Show` 組合設計與排片維護 | `XX%` |
| Member 4 | `XXXXXXXX` | `Booking`、`exception.*` 例外處理與訂／退票流程 | `XX%` |
| Member 5 | `XXXXXXXX` | `CinemaHallService`、`CinemaSystem` 與 `payment.*` 付款介面實作 | `XX%` |
| Member 6 | `XXXXXXXX` | `DataStorage`、`ui.CinemaGUI` / `ui.CinemaBranchPanel`、`CinemaSystemTest` 與報告整合 | `XX%` |
