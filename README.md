<div dir="rtl">

# نظام حجز المكاتب وقاعات الاجتماعات (T09)

**Co-Working Space Desk & Meeting Pod Booking** — المجموعة G14

برنامج بلغة Java لحجز المكاتب الفردية وقاعات الاجتماعات في مساحة عمل مشتركة.
يتصل عدة أعضاء بخادم واحد في الوقت نفسه، ويضمن الخادم أنه **لا يمكن لعضوين حجز المكان نفسه في الوقت نفسه**.

![النافذة الرئيسية](docs/screenshot.png)

## ماذا يستطيع العضو أن يفعل؟

- الدخول باسمه. الاسم الجديد يحصل على اشتراك تجريبي (`TRIAL`) مدته 30 يوماً.
- عرض الأماكن كلها، أو المكاتب فقط (`DESK`)، أو القاعات فقط (`POD`).
- حجز مكان بتحديد اليوم والوقت وعدد الأشخاص.
- عرض حجوزاته وحالة كل حجز.
- تسجيل الدخول إلى المكان (`Check in`) والخروج منه (`Check out`).
- إلغاء حجز لم يُستعمل بعد.

## متطلبات الموضوع وأين تحققت

| المطلوب | مكانه في المشروع |
|---|---|
| الوراثة | الكلاس المجرد `WorkspaceUnit`، ويرث منه `HotDesk` و`MeetingPod` |
| العميل والخادم | `BookingServer` على المنفذ 5000، و`ClientHandler` (خيط لكل عميل)، و`BookingClient` |
| التزامن | `BookingService`: استعمال `ConcurrentHashMap` مع `synchronized` لكل مكان على حدة |
| إثبات التزامن | `ConcurrencyTest`: عشرة عملاء يحجزون القاعة نفسها معاً، فينجح واحد فقط |
| قاعدة البيانات | أربعة جداول: `workspace_units` و`member_subscriptions` و`pod_bookings` و`usage_sessions` |
| JDBC | `BookingDAO`: استعمال `PreparedStatement`، ومعاملة فيها `commit` و`rollback` |
| الاستثناءات الخاصة | `TimeOverlapException` و`MembershipInactiveException` و`CapacityExceededException`، ومعها `InvalidBookingException` و`DatabaseException`، وكلها ترث من `BookingException` |
| الواجهة | `MainFrame` بمكتبة Swing، مع `SwingWorker` حتى لا تتجمد النافذة |
| السجل | `AppLogger`: يكتب على الشاشة وفي الملف `booking.log` |

## طريقة التشغيل

تحتاج إلى JDK 17 أو أحدث، وإلى MySQL (مثل WAMP Server).

### 1. قاعدة البيانات

شغّل MySQL، وافتح phpMyAdmin، ثم نفّذ الملف `database/desk_booking.sql` من تبويب **SQL**.

> **تنبيه:** هذا الملف يحذف قاعدة `desk_booking` القديمة وينشئها من جديد.

يستعمل البرنامج المستخدم `root` بكلمة مرور فارغة، وهو الإعداد الافتراضي في WAMP.
إن اختلف الإعداد عندك فغيّر `URL` و`USER` و`PASS` في `DBConnection.java`، ثم أعد البناء.

### 2. الخادم

<div dir="ltr">

```
java -jar dist/DeskBooking.jar server
```

</div>

### 3. العميل

يمكن تشغيله أكثر من مرة لتجربة عدة أعضاء:

<div dir="ltr">

```
java -jar dist/DeskBooking.jar
```

</div>

وللاتصال بخادم على جهاز آخر، اكتب عنوانه:

<div dir="ltr">

```
java -jar dist/DeskBooking.jar client 192.168.1.10
```

</div>

### من NetBeans

1. افتح المشروع من `File > Open Project`، ثم اختر `Clean and Build`.
2. شغّل `BookingServer.java` أولاً بأمر `Run File`.
3. شغّل `Main.java`.

لإنشاء ملف JAR جديد نفّذ `mvn package`، وستجده في `target/DeskBooking.jar`.

## تجارب مقترحة

| التجربة | النتيجة |
|---|---|
| `ahmed` و`sara` يحجزان القاعة نفسها في الوقت نفسه | ينجح الأول، ويظهر للثاني `TimeOverlapException` |
| الدخول باسم `omar` (اشتراكه منتهٍ) ثم الحجز | `MembershipInactiveException` |
| حجز `Pod Sahara` (6 مقاعد) لسبعة أشخاص | `CapacityExceededException` |
| الدخول باسم `ahmed`، واختيار حجز اليوم، ثم `Check in` ثم `Check out` | تتغير الحالة إلى `CHECKED IN` ثم `FINISHED` |
| إلغاء حجز بعد `Check in` | يُرفض الإلغاء |

حجز `ahmed` التجريبي يكون ليوم تنفيذ ملف SQL، فأعد تنفيذ الملف يوم العرض، ثم أعد تشغيل الخادم.

## ما فائدة Check in وCheck out؟

الحجز يعني أن العضو **ينوي** استعمال المكان، أما `Check in` و`Check out` فيسجلان ما **حدث فعلاً**:

- يحفظ الجدول `usage_sessions` وقت الدخول ووقت الخروج لكل حجز.
- يمكن من ذلك معرفة من حضر ومن حجز ولم يأتِ، وكم استُعمل المكان.
- لا يمكن إلغاء الحجز بعد `Check in`، فلا يضيع سجل الاستعمال.

يُسمح بـ`Check in` مرة واحدة، وفي يوم الحجز فقط. و`Check out` لا يأتي إلا بعده.

## كيف يمنع البرنامج الحجز المزدوج؟

1. تشترك خيوط كل العملاء في كائن `BookingService` **واحد**.
2. فيه `ConcurrentHashMap` يربط رقم كل مكان بقائمة حجوزاته.
3. فحص الوقت وإضافة الحجز يتمان داخل `synchronized` واحد، فلا ينفذهما للمكان نفسه إلا خيط واحد في كل مرة.
4. القفل هو قائمة ذلك المكان وحده، فمن يحجز مكاناً آخر لا ينتظر.
5. قاعدة البيانات حماية ثانية: معاملة تقفل صف المكان بـ`SELECT ... FOR UPDATE`، وتفحص مرة أخرى، ثم تضيف الحجز وتنفذ `commit`. وعند أي خطأ تنفذ `rollback`.

يتداخل حجزان في اليوم نفسه إذا تحقق هذا الشرط:

<div dir="ltr">

```
old.start < new.end  AND  old.end > new.start
```

</div>

ولرؤية الإثبات، اترك الخادم يعمل ونفّذ:

<div dir="ltr">

```
java -jar dist/DeskBooking.jar test
```

</div>

يجب أن تكون آخر الأسطر:

<div dir="ltr">

```
Booked: 1, rejected: 9
TEST PASSED: no double booking
```

</div>

## البروتوكول بين العميل والخادم

كل طلب سطر واحد، وتفصل بين أجزائه الفاصلة المنقوطة `;`.

| المعنى | الطلب | الرد |
|---|---|---|
| الدخول | `LOGIN;ahmed` | `OK;memberId` |
| قائمة الأماكن | `UNITS;ALL` أو `UNITS;DESK` أو `UNITS;POD` | أسطر `UNIT;id;name;type;info` ثم `END` |
| حجوزاتي | `MYBOOKINGS` | أسطر `BOOKING;id;unit;date;from;to;people;status` ثم `END` |
| حجز جديد | `BOOK;unitId;2027-01-20;09:00;11:00;4` | `OK;bookingId` |
| إلغاء | `CANCEL;bookingId` | `OK;cancelled` |
| دخول المكان | `CHECKIN;bookingId` | `OK;checked in` |
| الخروج منه | `CHECKOUT;bookingId` | `OK;checked out` |
| إنهاء الاتصال | `QUIT` | يُغلق الاتصال |

وعند أي خطأ يكون الرد `ERROR;ExceptionName;message`.

## المخططات

- [مخطط الكلاسات](docs/uml-class-diagram.md)
- مخطط قاعدة البيانات:

![مخطط قاعدة البيانات](docs/er-diagram.png)

## ملفات المشروع

| المجلد أو الملف | محتواه |
|---|---|
| `src/` | الكود، مقسماً إلى الحزم `model` و`exception` و`db` و`server` و`client` و`util` |
| `database/desk_booking.sql` | إنشاء الجداول والبيانات التجريبية |
| `dist/DeskBooking.jar` | البرنامج الجاهز للتشغيل |
| `docs/` | المخططات وصورة الشاشة |

</div>
