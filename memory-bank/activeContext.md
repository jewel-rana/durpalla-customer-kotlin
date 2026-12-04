# Active context — durpalla-customer-kotlin

## 2026-12-04 — Custom boat trip duration

- Open the custom trip request form with a one-hour duration. Keep both times editable.

## 2026-12-04 — Pending boat trip reminders

- Group request status, travel details, itinerary and bids. Show driver reminder availability, remaining sends, and the ten-minute countdown on pending requests.

## 2026-12-04 — Home badge and custom boat entry points

- Draw the unread badge above the bell surface so the count can extend past the circle. Open the existing custom trip form from Boat Search and My Trip Requests.
- Show a rounded Request Trip floating action button at the bottom right of My Trip Requests.

## 2026-12-04 — Customer notification inbox

- Persist received customer pushes per account, merge the existing account feed, and share unread state between Home and the notification list.

## 2026-12-04 — Top Boats prices

- Read the advertised from_price and show Price unavailable when a boat has no configured rate.

## 2026-12-04 — Customer notification previews

- Use notification copy from the FCM payload, ignore silent events without display content, and expand launch, bus, and offer images from trusted HTTPS hosts.

## 2026-12-04 — Calls after trip completion

- Check the gateway for call eligibility on customer trip screens and hide calling when the trip ends.

## 2026-12-03 — Incoming controls on the call route

- Show the shared Answer and Decline controls when the customer call route sees an incoming ringing session. Require microphone permission before answering.

## 2026-12-03 — Delayed incoming call alerts

- Verify the call is still ringing against Firestore before posting an alert. Use one alert path for FCM and Pusher and require successful API acceptance before joining.
- Reuse Firebase authentication using the gateway's prefixed customer UID.

## 2026-12-03 — Agora audio routing

- Let Agora manage earpiece and speaker routing for voice calls and surface immediate channel join failures.

## 2026-12-02 — Home launch photo

- Use the Green Line water bus photo from Durpalla Web as the home hero image.

## 2026-12-02 — Boat bid and cancellation confirmation

- Open the selected bid from an actionable customer push and confirm acceptance or decline there. Confirm trip request cancellation before sending it.

## 2026-12-02 — Future custom boat departures

- Default to tomorrow once 9 AM has passed in Dhaka and validate that the selected departure is still in the future before submitting.

## 2026-12-02 — Custom boat route and bids

- Choose boarding, destination, and optional stops before requesting bids. Open a dedicated details screen to review the route, refresh offers, and accept one bid.

## 2026-12-02 — Custom boat trip details

- Load request details and bids together. Show loading, retry, and no-bid states, and use the linked driver trip ID for calling.

## 2026-12-02 — Custom trip submission

- Open My trip requests after successful submission so customers can see the newly opened request before drivers bid.

## 2026-12-02 — Production code and secrets

- Added agent rules for secure, production-grade code and runtime secret handling.

## 2026-12-02 — Immediate Paribahan seat holds

- Tap a Paribahan seat to hold it immediately. Checkout groups same-trip holds and shows when supplier confirmation is pending.

## 2026-11-30 — Google Play release media
- Captured Dhaka → Barishal bus search, Green Line results for 1–2 December 2026, and the seat map from the connected customer app. Prepared the listing icon, feature graphic, route preview, and Play Console instructions in the release delivery folder.
- Verified the version-code 8 release APK targets API 35. Google Play requires API 36 for new phone app and update submissions. The sandbox checkout recording and driver-calling declaration evidence require separate verification.

## 2026-11-30 — Hosted payment return verification

- Hosted payment return paths open the native verification screen. Success requires the API's explicit paid result for the same booking. Unconfirmed payments remain eligible for a status recheck.

## 2026-11-30 — Existing customer sign-in

- Removed the alternate OTP button from password sign-in. Existing new-account and password-recovery OTP flows still use their original entry points.

## 2026-12-01 — Invoice from booking confirmation push

- Booking-confirmed notification taps open the paid invoice preview after app startup or sign-in. The app fetches the signed preview via the authenticated booking details API.

## 2026-12-01 — Customer App Links

- Verified Durpalla /go links and linked push notifications route to offers, bus/launch details, operator pages, or authenticated payment. Deployment requires the Play signing fingerprint on the storefront.

## 2026-11-30 — Release Build & Signing Parity with Flutter

- Copied release signing credentials (`upload-keystore.jks` & `key.properties`) from `durpalla-flutter-app`.
- Configured `signingConfigs.release` in `app/build.gradle.kts` using `key.properties`.
- Incremented `versionCode` from 7 (Flutter release version `1.0.7+7`) to `8` (`versionName` remains `"2.0.0"`).
- Successfully generated signed release APK and release AAB (`app-release.apk` & `app-release.aab`).
- Added `key.properties` to `.gitignore`.

## 2026-11-26 — macOS debug script

- Collect authorized ADB devices with Bash 3-compatible commands.
- Resolve the installed Android SDK on macOS or Linux and repair a stale SDK path in local.properties before building.

## 2026-11-26 — Home refresh, checkout totals and profile email

- Home supports pull to refresh. Checkout pins the fare, inclusive service charge, total and confirmation above policy consent.
- Profiles with an unverified saved email can request and enter an email OTP. The gateway must record genuine email verification separately from mobile verification and reset it on an address change to cover all mobile registrations.

## 2026-11-26 — Supplier customer policies

- Display supplier terms and cancellation policy links on trip details, checkout, payment and ticket details when configured.

## 2026-11-26 — Booked seat AC label

- Show AC or Non-AC on ticket items only when the gateway provides an explicit flag.

## 2026-11-26 — Booking payment window and confirmation

- Show Pay now on ticket details for pending and reserved bookings within the gateway payment window. Refresh the booking at the deadline.

## 2026-11-26 — Messenger support link

- Request device unlock when needed before handing the Messenger support conversation to an external browser. Show phone/email guidance when the link cannot launch.

## 2026-11-26 — Gateway payment verification

- The payment result screen displays success only when the gateway API returns verified paid status. Pending or unavailable verification can be rechecked without restarting payment.

## 2026-11-26 — Multi-seat Paribahan reservations

- Select Paribahan seats together and hold them in one supplier request so the cart can check out with one reservation. Release an existing hold before changing its seats.

## 2026-11-26 — Guest transport seat holds

- Transport seats can be held as a guest. Checkout prompts for sign-in. The gateway supplies guest contact details for Paribahan holds.

## 2026-11-25 — Mobile sign-in cursor

- Render Bangladesh phone separators through Compose's visual transformation so fast typing and edits keep the cursor aligned with the raw digits.

## 2026-11-25 — Sign-in before transport seat holds

- Guests can browse trip details. Selecting a seat prompts sign-in before any hold request. Signing in returns to the same trip. Seat holds require a signed-in profile with a registered mobile number, and supplier holds use the profile's contact details.

## 2026-11-25 — Ticket details and language
- Customer ticket details read grouped booking items and boarding names from the customer booking endpoint. Booking and ticket cancellation actions follow gateway eligibility and submit selected IDs to the customer cancellation endpoint.
- Compose looks up bundled strings using the saved app language. One session observer applies locale changes and refreshes remote translations.

## 2026-11-25 — Home service shortcuts
- Explicit home service shortcuts open the requested search form even if the Search tab previously saved another service.

## 2026-11-25 — Ghat suggestions with the keyboard open
- Limit inline ghat suggestions to the space above the keyboard and scroll the focused field and list into view together. Keep the swap button centered between fields.

## 2026-11-25 — Checkout policy consent
- Payment prechecks the policy checkbox when checkout passes consent for the booking. Other payment entry points start with the checkbox unchecked.

## 2026-11-25 — Transport search and payment return
- Ghat suggestions render within the keyboard-aware search form. Available and booked seats have distinct styles, and cabin status class labels are localized.
- Payment WebView handles both gateway status and storefront result callbacks with native payment verification. The signed-in ticket screen provides the invoice.

## 2026-11-25 — Seat hold and release realtime
- Native layouts consume the gateway's `item.*` seat events and retain support for legacy `cart.item.*` names. Paribahan uses the gateway's hashed trip channel and reloads availability without resetting the current seat map controls.
- Local Android builds target the production API and auth URLs without a LAN DNS override. The public Pusher settings match both production gateways and passed a supplier-channel subscription check. Firebase uses the existing Android client configuration.

## 2026-11-23 — Call setup failure handling
- Incoming call setup failures are caught in Pusher, FCM, notification, and activity paths; notification Accept no longer starts a duplicate uncaught accept coroutine.
- Local apigw has no `storage/app/firebase/service-account.json`, so `GET /auth/firebase-token` returns `FIREBASE_NOT_CONFIGURED`; calls still need that server credential to work.

## 2026-11-23 — Guest supplier seat holds
- Paribahan seat selection stays guest-accessible. The seat-hold form collects passenger name/mobile, prefilled from the signed-in profile when available and editable; checkout remains sign-in gated.
- Passenger details are kept in the trip screen state until the user leaves it; held supplier bookings receive the values with the lock request.

## 2026-11-23 — Local API debug build
- Debug `.env` points to `http://apigw.durpalla.site/api/v1`; the desktop resolves this hostname to loopback, so `API_DNS_OVERRIDE=192.168.0.136` maps it to the desktop LAN IP in the debug OkHttp client. Debug-only network security permits cleartext for this host; the base policy remains HTTPS-only.
- `./gradlew installDebug` succeeded on the connected RMX3286 (Android 13); app logcat confirmed local API calls return HTTP 200.

## 2026-11-23 — Paribahan (partner bus) parity with durpalla-web `42cbd55`
- **Trip ids are strings** (`pb:123` for Paribahan): `TripSummary.tripId`, `CartItem.tripId`, `TripDetailsVm`, `Routes.trip(id, type, bookToken)` → `trip/{id}/{type}?bt={bt}` (id `Uri.encode`d). Compare trip ids as strings.
- **book_token**: parsed from search rows, passed via nav `bt`, sent as `GET trip/{id}?book_token=`; merged into trip data if API omits it.
- **cart/add**: when trip has `book_token` → JSON body (`SupplierLock`: seat_ids = `supplier_seat_id`, seat_lbls, ticket_prices, passenger name/mobile from session user, boarding point id/name) + `Idempotency-Key`; otherwise unchanged form post. Lock id falls back to `booking_id`; meta stores `trip_id`, `supplier`, `book_token`, `booking_id`, boarding.
- **cart/unlock**: `TripRepository.releaseLock(item)` adds `supplier` + `booking_id` (used by trip screen, checkout remove, expiry).
- **Results**: departure clock from `leaving_time` → ISO `leaving_at` (`displayClock` in `Boarding.kt`); fare also from `base_fare`.
- Checkout `order/confirm` vs `booking/confirm`, boarding picker/lock and cart-meta merge were already ported; added missing `boarding_point`/`boarding_hint`/`boarding_required` strings (EN/BN).

## 2026-11-22 — Password Change & Show/Hide Toggle
- **Password Change API payload**:
  - Backend `MyApiController::changePassword` specifically validates `'password'` and `'confirm_password' => 'required|same:password'`.
  - Updated `ProfileRepository.changePassword` to pass both `confirm_password` and `password_confirmation`.
  - Enhanced `JsonObject.success` helper to recognize `status: "success"` as well as boolean / string `success` and `status`.
- **Show/Hide Password Toggle**:
  - Added visibility toggle icon buttons (`Icons.Default.Visibility` / `Icons.Default.VisibilityOff`) to all three password fields (Current password, New password, Confirm password) in `ChangePasswordScreen`.
  - Updated inputs to switch between `VisualTransformation.None` and `PasswordVisualTransformation()`.
  - Added modern `RoundedCornerShape(14.dp)` matching authentication inputs.
  - Aligned client validation with backend constraints (minimum 6 characters, required fields).

## 2026-11-22 — My Trip Requests & Booking Details Improvements
- **My Trip Requests screen (`BoatMyTripRequestsScreen`)**:
  - Auto-cancelled logic for expired requests: Evaluates `isExpired` against `status == "expired"`, `expires_at`, `ends_at`, or `starts_at` in the past.
  - Automatically marks and labels expired items with an "Auto Cancelled" / "Cancelled" red pill (`Brand.Error` on light red background).
  - Hides the "Cancel Request" action button completely for expired, cancelled, and awarded requests (prevents no-op actions).
  - Disables accepting bids on expired/cancelled trip requests.
  - Human-friendly date/time formatting: Converts raw ISO timestamps (`starts_at`, `ends_at`) to formatted strings like `22 Nov 2026, 9:00 AM – 6:00 PM` or `22 Nov 2026, 9:00 AM`.
  - Added localized string `auto_cancelled` in EN and BN.
- **Booking Details & Ticket Screens Enhancements (`TicketScreens.kt`)**:
- **Items section visibility**: When a booking has no items (`b.items.isEmpty()`), the items section header and card are completely hidden.
- **Service name badge**: Top right corner of the HeroGradient booking card displays the detected service name (Hotel, Boat, Entertainment, Tour, Launch, Bus).
- **Conditional QR rendering**: Live QR code with centered logo renders only when payment/booking status is successful/confirmed/completed. For unpaid, pending, or failed states, an empty QR placeholder box with a QR outline icon, payment status label, and hint is displayed.
- **Highlighted download invoice**: Download invoice button is highlighted as a full-width primary button (`Brand.Primary` container, white text, elevated). String keys `download_invoice` added for EN and BN.
- **Payment method & gateway info**: Shows payment method and gateway rows inside booking details info card when available from API response.

## 2026-11-21 — Full feature & real-API parity with `durpalla-flutter-app`

- **Transport search by Ghat ID (`GhatPlace`):** `GhatPlaceField` loads initial `trip/ghat-suggestions` on focus (`q=""`), filters as user types, clears unpicked text on blur, disables Search until both `fromId > 0` and `toId > 0` are selected, and sends `from_location_id` & `to_location_id` to `GET search`.
- **Seat / cabin grid orientation & chrome (`TripDetailsScreen`):** Renders outer `cabin_row` keys as vertical columns left→right (`Row` of `Column`s), preserves empty `[]` columns as aisle gaps, prefers `seat` tab for bus/train and `cabin` for launch, adds `Door ——— Driver` / `River side ——— Bank side` / `Engine ——— Toilet / Exit` header chrome, and adds launch class filter chips.
- **Results filters:** Added departure time-of-day chips (Morning / Afternoon / Night) and operator chips on `ResultsScreen`.
- **Verticals completed:**
  - **Boats:** Boat type filter chips (`House Boat`, `Speed Boat`, `Steamer`, `Fishing Boat`), user date/time pickers + 6:00 AM–10:00 PM service hours guard (`BoatServiceHours`), and `BoatMyTripRequestsScreen` (`listTripRequests`, `tripRequest`, `bids`, `acceptBid`, `cancelTripRequest`).
  - **Entertainment:** Object-safe label coercion (`city: {id, name}`), `slot_templates` picker when `capacity_mode == "slot"`, per-`ticket_types` quantity steppers (0–20), and venue reviews (`GET/POST entertainment/{id}/reviews`).
  - **Hotels:** Adults/children selectors, multi-room quantity steppers, kind filter chips (`hotel`/`resort`/`homestay`), and hotel review submission dialog (`POST hotel/{id}/reviews`).
- **Profile, Auth, CMS & Checkout compliance:**
  - Interactive circular drag + zoom **100×100 JPEG cropper** (`AvatarCropDialog`) + multipart `avatar` upload to `my/profile`.
  - `ChangePasswordScreen` calling `POST my/password/change`.
  - Real `GET faq`, `GET page/{slug}` (`terms-and-conditions`, `privacy-policy`, `return-and-refund-policy`, `about-us`), and dynamic support contacts/WhatsApp/Messenger/addresses from `site/init` & `public/app-config`.
  - Mandatory Cancellation/Refund + Terms + Privacy agreement checkbox on `PaymentMethodsScreen` and multi-page pagination on `TicketsScreen`.
- **Home & Assets:** Wired `appConfig()` + `site/init` service filtering, maintenance banner, Top Boats & Top Entertainment carousels; copied `SolaimanLipi` fonts, `api_cert.pem`, and hero images from `durpalla-flutter-app/assets/`; made `USE_MOCK_CALLS` default to `false` (configurable via `local.properties`).
