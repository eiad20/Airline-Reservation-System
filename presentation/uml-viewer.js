// zero-pixelation interactive vector SVG UML class diagram + smooth zoom/pan/focus modal
(function () {
    const SVG_NS = 'http://www.w3.org/2000/svg';
    const CANVAS_W = 2400;
    const CANVAS_H = 1445;

    // package bounds for 1-click camera zoom focus
    const REGIONS = {
        all:        { x: 0,    y: 0,   w: 2400, h: 1445, label: 'Full System UML (All 5 Modules)' },
        flights:    { x: 20,   y: 20,  w: 710,  h: 545,  label: 'M1 — Flights & Generic Sort (Omar)' },
        users:      { x: 745,  y: 20,  w: 730,  h: 545,  label: 'M2 — Users & Validation (Eiad)' },
        app:        { x: 1490, y: 20,  w: 890,  h: 545,  label: 'M5 — Facade, Util & JavaFX UI (Mohamed)' },
        booking:    { x: 20,   y: 580, w: 740,  h: 845,  label: 'M3 — Booking, Seats & Tickets (Zeiad)' },
        payment:    { x: 775,  y: 580, w: 830,  h: 845,  label: 'M4 — Payment & Pricing (Kassab)' },
        storage:    { x: 1620, y: 580, w: 760,  h: 365,  label: 'M4 — CSV Storage & Seeding (Kassab)' },
        exceptions: { x: 1620, y: 960, w: 760,  h: 465,  label: 'M2 — Custom Exception Hierarchy (Eiad)' }
    };

    const NAMESPACES = [
        { id: 'flights',    title: 'M1 · airline.flights + SortUtils (Omar)',         x: 30,   y: 30,  w: 690, h: 525, color: '#38bdf8' },
        { id: 'users',      title: 'M2 · airline.users (Eiad)',                       x: 755,  y: 30,  w: 710, h: 525, color: '#4ade80' },
        { id: 'app',        title: 'M5 · airline + airline.ui + IdGenerator (Mohamed)', x: 1500, y: 30, w: 870, h: 525, color: '#60a5fa' },
        { id: 'booking',    title: 'M3 · airline.booking (Zeiad)',                    x: 30,   y: 590, w: 720, h: 825, color: '#fbbf24' },
        { id: 'payment',    title: 'M4 · airline.payment (Kassab + Eiad Invoice)',    x: 785,  y: 590, w: 810, h: 825, color: '#c084fc' },
        { id: 'storage',    title: 'M4 · airline.storage (Kassab)',                   x: 1630, y: 590, w: 740, h: 345, color: '#2dd4bf' },
        { id: 'exceptions', title: 'M2 · airline.exceptions (Eiad)',                  x: 1630, y: 970, w: 740, h: 445, color: '#f87171' }
    ];

    const CLASSES = [
        // ===== M1 FLIGHTS =====
        { ns: 'flights', id: 'Searchable', x: 50, y: 72, w: 185, stereo: '«interface»', name: 'Searchable', color: '#38bdf8',
          fields: [], methods: ['+ matches(keyword): boolean'] },
        { ns: 'flights', id: 'Comparable', x: 255, y: 72, w: 185, stereo: '«interface»', name: 'Comparable<Flight>', color: '#38bdf8',
          fields: [], methods: ['+ compareTo(other): int'] },
        { ns: 'flights', id: 'SortUtils', x: 465, y: 72, w: 235, stereo: '«utility»', name: 'SortUtils', color: '#38bdf8',
          fields: [], methods: ['+ <T> sort(List<T>): void', '+ <T> sort(List<T>, Comparator): void'] },

        { ns: 'flights', id: 'Flight', x: 50, y: 175, w: 270, stereo: '«abstract»', name: 'Flight', color: '#38bdf8',
          fields: ['- flightId, origin, destination', '- departureTime, arrivalTime', '- basePrice, aircraft, airline'],
          methods: ['+ calculatePrice(): double *', '+ getFlightType(): String *', '+ compareTo(Flight): int'] },
        { ns: 'flights', id: 'FlightManager', x: 350, y: 175, w: 350, name: 'FlightManager', color: '#38bdf8',
          fields: ['- HashMap<String, Flight> flights'],
          methods: ['+ addFlight(f) / removeFlight(id)', '+ findById(id): Flight', '+ search(origin, dest, date): List', '+ getSorted(cmp): List<Flight>'] },

        { ns: 'flights', id: 'DomesticFlight', x: 50, y: 382, w: 145, name: 'DomesticFlight', color: '#38bdf8',
          fields: [], methods: ['+ calculatePrice()'] },
        { ns: 'flights', id: 'InternationalFlight', x: 205, y: 382, w: 165, name: 'InternationalFlight', color: '#38bdf8',
          fields: ['- visaRequired, taxes'], methods: ['+ calculatePrice()'] },
        { ns: 'flights', id: 'CharterFlight', x: 380, y: 382, w: 145, name: 'CharterFlight', color: '#38bdf8',
          fields: ['- fixedPrice, minPax'], methods: ['+ calculatePrice()'] },
        { ns: 'flights', id: 'Airline', x: 540, y: 355, w: 160, name: 'Airline', color: '#38bdf8',
          fields: ['- name, code'], methods: ['+ getName/Code()'] },
        { ns: 'flights', id: 'Aircraft', x: 540, y: 448, w: 160, name: 'Aircraft', color: '#38bdf8',
          fields: ['- model, capacity', '- seatsPerRow'], methods: [] },
        { ns: 'flights', id: 'FlightComparators', x: 50, y: 472, w: 475, stereo: '«utility»', name: 'FlightComparators', color: '#38bdf8',
          fields: [], methods: ['+ byPrice() · byDeparture() · byDuration() · byDestination()'] },

        // ===== M2 USERS =====
        { ns: 'users', id: 'Person', x: 780, y: 72, w: 290, stereo: '«abstract»', name: 'Person', color: '#4ade80',
          fields: ['- id, name, email, phone, passwordHash'],
          methods: ['+ hashPassword(plain): String', '+ checkPassword(plain): boolean', '+ getRole(): String *'] },
        { ns: 'users', id: 'UserManager', x: 1110, y: 72, w: 335, name: 'UserManager', color: '#4ade80',
          fields: ['- HashMap<String, Person> users'],
          methods: ['+ register(p) / restoreUser(p)', '+ login(email, pass): Person', '+ findById(id): Passenger', '+ getAllUsers() / removeUser(id)'] },

        { ns: 'users', id: 'Admin', x: 780, y: 245, w: 145, name: 'Admin', color: '#4ade80',
          fields: [], methods: ['+ getRole(): "ADMIN"'] },
        { ns: 'users', id: 'Passenger', x: 945, y: 235, w: 280, stereo: '«abstract»', name: 'Passenger', color: '#4ade80',
          fields: ['- passport, nationality', '- List<String> bookingIds', '- double walletBalance'],
          methods: ['+ deposit(amt) / withdraw(amt)', '+ addBookingId(id): void'] },
        { ns: 'users', id: 'Discountable', x: 1255, y: 245, w: 190, stereo: '«interface»', name: 'Discountable', color: '#4ade80',
          fields: [], methods: ['+ getDiscountRate(): double'] },

        { ns: 'users', id: 'RegularPassenger', x: 780, y: 432, w: 155, name: 'RegularPassenger', color: '#4ade80',
          fields: [], methods: ['+ getRole(): "REGULAR"'] },
        { ns: 'users', id: 'FrequentFlyer', x: 948, y: 422, w: 165, name: 'FrequentFlyer', color: '#4ade80',
          fields: ['- int miles'], methods: ['+ getDiscountRate(): 0.10', '+ addMiles/deductMiles()'] },
        { ns: 'users', id: 'VIPPassenger', x: 1126, y: 422, w: 155, name: 'VIPPassenger', color: '#4ade80',
          fields: ['- int extraBaggageKg'], methods: ['+ getDiscountRate(): 0.20'] },
        { ns: 'users', id: 'Validator', x: 1295, y: 365, w: 150, stereo: '«utility»', name: 'Validator', color: '#4ade80',
          fields: [], methods: ['+ validateEmail()', '+ validatePassport()', '+ validateCard()'] },

        // ===== M5 APP & UI =====
        { ns: 'app', id: 'Main', x: 1525, y: 72, w: 185, name: 'Main', color: '#60a5fa',
          fields: ['- ReservationSystem rs', '- FileStorage storage'],
          methods: ['+ start(Stage)', '+ stop() -> saveAll()'] },
        { ns: 'app', id: 'ReservationSystem', x: 1735, y: 72, w: 345, name: 'ReservationSystem (Facade)', color: '#60a5fa',
          fields: ['- flightMgr, userMgr, bookingMgr, paymentMgr'],
          methods: ['+ bookAndPay(p, fId, seat, method)', '+ holdSeat() / confirmPaid() / abandonCheckout()', '+ cancelBooking(id) / removeFlight/Passenger()'] },
        { ns: 'app', id: 'IdGenerator', x: 2105, y: 72, w: 245, stereo: '«utility»', name: 'IdGenerator', color: '#60a5fa',
          fields: ['- Map<String, Integer> highest'],
          methods: ['+ next(prefix, start): String', '+ observe(id): void'] },

        { ns: 'app', id: 'MainFrame', x: 1525, y: 248, w: 260, name: 'MainFrame', color: '#60a5fa',
          fields: ['- Map<Screen, Node> screens', '- FileStorage storage'],
          methods: ['+ show(Screen) / onPaid()', '+ applyTheme(Theme)'] },
        { ns: 'app', id: 'Navigator', x: 1810, y: 248, w: 165, name: 'Navigator', color: '#60a5fa',
          fields: ['- Consumer<Screen>'], methods: ['+ install(handler)', '+ goTo(Screen)'] },
        { ns: 'app', id: 'Screen', x: 1995, y: 248, w: 165, stereo: '«enumeration»', name: 'Screen', color: '#60a5fa',
          fields: ['LOGIN, RADAR, FLIGHTS', 'BOOKING, BOOKINGS', 'PAYMENT, ADMIN'], methods: [] },
        { ns: 'app', id: 'UiErrors', x: 2180, y: 248, w: 170, stereo: '«utility»', name: 'UiErrors', color: '#60a5fa',
          fields: [], methods: ['+ run(Action): boolean', '- show(msg): Alert'] },

        { ns: 'app', id: 'UIPanels', x: 1525, y: 392, w: 545, stereo: '«JavaFX Views»', name: 'UI Screens & Overlays', color: '#60a5fa',
          fields: ['LoginPanel · RadarView · PassportCover/Overlay · FlightsPanel', 'BookingPanel (Cinema Seats) · PaymentPanel (Thermal Receipt)', 'MyBookingsPanel · TicketView · AdminPanel'],
          methods: [] },
        { ns: 'app', id: 'Theme', x: 2095, y: 392, w: 255, stereo: '«enumeration»', name: 'Theme + Adapters', color: '#60a5fa',
          fields: ['9 Live Themes (Navy, Ivory, Venice...)'],
          methods: ['BookingServiceAdapter', 'BookingStampSource'] },

        // ===== M3 BOOKING =====
        { ns: 'booking', id: 'Seat', x: 55, y: 635, w: 265, stereo: '«abstract»', name: 'Seat', color: '#fbbf24',
          fields: ['- seatNumber, available', '- priceMultiplier'],
          methods: ['+ getSeatClass(): String *', '+ getExtraServices(): List *', '~ setAvailable(flag): void'] },
        { ns: 'booking', id: 'SeatMap', x: 355, y: 635, w: 370, name: 'SeatMap', color: '#fbbf24',
          fields: ['- String flightId', '- List<Seat> seats'],
          methods: ['+ getSeat(num) / getAvailableSeats()', '+ reserve(num) / release(num)'] },

        { ns: 'booking', id: 'EconomySeat', x: 55, y: 825, w: 145, name: 'EconomySeat', color: '#fbbf24',
          fields: [], methods: ['1.0x multiplier'] },
        { ns: 'booking', id: 'BusinessSeat', x: 212, y: 825, w: 145, name: 'BusinessSeat', color: '#fbbf24',
          fields: [], methods: ['2.0x multiplier'] },
        { ns: 'booking', id: 'FirstClassSeat', x: 369, y: 825, w: 155, name: 'FirstClassSeat', color: '#fbbf24',
          fields: [], methods: ['3.5x multiplier'] },
        { ns: 'booking', id: 'BookingStatus', x: 545, y: 805, w: 180, stereo: '«enumeration»', name: 'BookingStatus', color: '#fbbf24',
          fields: ['PENDING', 'CONFIRMED', 'CANCELLED'], methods: [] },

        { ns: 'booking', id: 'Booking', x: 55, y: 948, w: 310, name: 'Booking', color: '#fbbf24',
          fields: ['- bookingId, passenger, flight, seat', '- status, createdAt, paymentId'],
          methods: ['+ confirm(paymentId) / cancel()', '+ changeSeat(Seat) / isModifiable()'] },
        { ns: 'booking', id: 'Ticket', x: 55, y: 1135, w: 310, name: 'Ticket', color: '#fbbf24',
          fields: ['- String ticketId (TK-6001+)', '- Booking booking'],
          methods: ['+ displayInfo() / toString()'] },
        { ns: 'booking', id: 'BookingManager', x: 395, y: 948, w: 330, name: 'BookingManager', color: '#fbbf24',
          fields: ['- HashMap<String, Booking> bookings', '- HashMap<String, SeatMap> seatMaps'],
          methods: ['+ getSeatMap(flightId): SeatMap', '+ createBooking(p, f, s): Booking', '+ confirmBooking(id, payId): Ticket', '+ cancelBooking(id) / changeSeat()', '+ getTicket(id) / restoreBooking(b)', '+ getModificationRestriction()'] },

        // ===== M4 PAYMENT =====
        { ns: 'payment', id: 'Payable', x: 810, y: 635, w: 280, stereo: '«interface»', name: 'Payable', color: '#c084fc',
          fields: [], methods: ['+ processPayment(amount): boolean', '+ refund(amount): void'] },
        { ns: 'payment', id: 'PaymentStatus', x: 1120, y: 635, w: 185, stereo: '«enumeration»', name: 'PaymentStatus', color: '#c084fc',
          fields: ['PENDING, COMPLETED', 'FAILED, REFUNDED'], methods: [] },
        { ns: 'payment', id: 'CardNetwork', x: 1320, y: 635, w: 255, stereo: '«enumeration»', name: 'CardNetwork', color: '#c084fc',
          fields: ['VISA · MASTERCARD · AMEX · DISC'],
          methods: ['+ detect(cardNumber): CardNetwork'] },

        { ns: 'payment', id: 'Payment', x: 810, y: 760, w: 345, stereo: '«abstract»', name: 'Payment', color: '#c084fc',
          fields: ['- paymentId, bookingId, amount', '- status, payer'],
          methods: ['+ getPaymentType(): String *', '# prepareChargeAmount / Refund()', '+ equals/hashCode by paymentId'] },
        { ns: 'payment', id: 'PaymentManager', x: 1185, y: 760, w: 385, name: 'PaymentManager', color: '#c084fc',
          fields: ['- HashMap<String, Payment> payments', '- PricingService pricingService'],
          methods: ['+ pay(Booking, Payment): Payment', '+ refund(bookingId): void', '+ findByBookingId() / getHistory()', '+ generateInvoice(b, p): Invoice', '+ restorePayment(p): void'] },

        { ns: 'payment', id: 'CreditCardPayment', x: 810, y: 970, w: 245, name: 'CreditCardPayment', color: '#c084fc',
          fields: ['- cardNumber, expiry'],
          methods: ['+ getPaymentType(): "CARD"', '+ getMaskedCardNumber()', '+ processPayment() -> Validator'] },
        { ns: 'payment', id: 'WalletPayment', x: 1075, y: 970, w: 240, name: 'WalletPayment', color: '#c084fc',
          fields: ['(stateless -> uses Passenger)'],
          methods: ['+ getPaymentType(): "WALLET"', '+ processPayment -> withdraw()', '+ refund -> deposit()'] },
        { ns: 'payment', id: 'CashPayment', x: 1335, y: 970, w: 235, name: 'CashPayment', color: '#c084fc',
          fields: [],
          methods: ['+ getPaymentType(): "CASH"', '+ processPayment / refund()'] },

        { ns: 'payment', id: 'PricingService', x: 810, y: 1155, w: 370, name: 'PricingService', color: '#c084fc',
          fields: ['+ SERVICE_FEE = 25.0'],
          methods: ['+ calculateFinalPrice(f, s, p): double', '+ getDiscountRate(p): double', '+ round2(value): double'] },
        { ns: 'payment', id: 'Invoice', x: 1205, y: 1155, w: 365, name: 'Invoice (Eiad integration)', color: '#c084fc',
          fields: ['- Booking booking, Payment payment', '- baseFare, discount, fee, total'],
          methods: ['+ formatReceipt(): String', '+ displayInfo(): void'] },

        // ===== M4 STORAGE =====
        { ns: 'storage', id: 'FileStorage', x: 1655, y: 635, w: 350, name: 'FileStorage', color: '#2dd4bf',
          fields: ['- Path dataDir ("data")'],
          methods: ['+ saveAll(ReservationSystem)', '+ loadAll(rs) / loadAllLenient(rs)', '+ backupExistingCsvs(): Path', 'Order: flights -> users -> bookings -> payments'] },
        { ns: 'storage', id: 'CsvUtil', x: 2035, y: 635, w: 310, stereo: '«utility»', name: 'CsvUtil', color: '#2dd4bf',
          fields: [],
          methods: ['+ quote(field): String', '+ writeLine(fields): String', '+ parseLine(line): List<String>'] },
        { ns: 'storage', id: 'DataSeeder', x: 2035, y: 785, w: 310, name: 'DataSeeder', color: '#2dd4bf',
          fields: [],
          methods: ['+ seed(rs) (6 flights, 4 users)', '+ seedDemoShowcase(rs) (28 flights)'] },

        // ===== M4 EXCEPTIONS =====
        { ns: 'exceptions', id: 'AirlineException', x: 1655, y: 1015, w: 335, stereo: '«checked · extends Exception»', name: 'AirlineException', color: '#f87171',
          fields: [], methods: ['+ AirlineException(msg [, cause])'] },
        { ns: 'exceptions', id: 'InvalidInputException', x: 2025, y: 1015, w: 320, stereo: '«unchecked · RuntimeException»', name: 'InvalidInputException', color: '#f87171',
          fields: [], methods: ['+ InvalidInputException(msg)'] },

        { ns: 'exceptions', id: 'FlightNotFoundException', x: 1655, y: 1135, w: 220, name: 'FlightNotFoundException', color: '#f87171', fields: [], methods: [] },
        { ns: 'exceptions', id: 'SeatNotAvailableException', x: 1890, y: 1135, w: 225, name: 'SeatNotAvailableException', color: '#f87171', fields: [], methods: [] },
        { ns: 'exceptions', id: 'BookingNotFoundException', x: 2130, y: 1135, w: 215, name: 'BookingNotFoundException', color: '#f87171', fields: [], methods: [] },
        { ns: 'exceptions', id: 'InvalidPassengerException', x: 1655, y: 1215, w: 250, name: 'InvalidPassengerException', color: '#f87171', fields: [], methods: [] },
        { ns: 'exceptions', id: 'PaymentFailedException', x: 1930, y: 1215, w: 415, name: 'PaymentFailedException', color: '#f87171', fields: [], methods: ['+ PaymentFailedException(msg, cause)'] },
        { ns: 'exceptions', id: 'InsufficientFundsException', x: 1930, y: 1315, w: 415, name: 'InsufficientFundsException', color: '#f87171',
          fields: ['- double balance, amount'], methods: ['+ getBalance() / getAmount()'] }
    ];

    // intra-module edges (always visible)
    const INTRA_EDGES = [
        // M1
        { from: 'Flight', to: 'Searchable', type: 'impl', color: '#38bdf8' },
        { from: 'Flight', to: 'Comparable', type: 'impl', color: '#38bdf8' },
        { from: 'DomesticFlight', to: 'Flight', type: 'ext', color: '#38bdf8' },
        { from: 'InternationalFlight', to: 'Flight', type: 'ext', color: '#38bdf8' },
        { from: 'CharterFlight', to: 'Flight', type: 'ext', color: '#38bdf8' },
        { from: 'FlightManager', to: 'Flight', type: 'agg', color: '#38bdf8' },
        { from: 'FlightManager', to: 'SortUtils', type: 'dep', color: '#38bdf8' },
        { from: 'Flight', to: 'Airline', type: 'assoc', color: '#38bdf8' },
        { from: 'Flight', to: 'Aircraft', type: 'assoc', color: '#38bdf8' },
        // M2
        { from: 'Admin', to: 'Person', type: 'ext', color: '#4ade80' },
        { from: 'Passenger', to: 'Person', type: 'ext', color: '#4ade80' },
        { from: 'RegularPassenger', to: 'Passenger', type: 'ext', color: '#4ade80' },
        { from: 'FrequentFlyer', to: 'Passenger', type: 'ext', color: '#4ade80' },
        { from: 'VIPPassenger', to: 'Passenger', type: 'ext', color: '#4ade80' },
        { from: 'FrequentFlyer', to: 'Discountable', type: 'impl', color: '#4ade80' },
        { from: 'VIPPassenger', to: 'Discountable', type: 'impl', color: '#4ade80' },
        { from: 'UserManager', to: 'Person', type: 'agg', color: '#4ade80' },
        { from: 'UserManager', to: 'Validator', type: 'dep', color: '#4ade80' },
        // M3
        { from: 'EconomySeat', to: 'Seat', type: 'ext', color: '#fbbf24' },
        { from: 'BusinessSeat', to: 'Seat', type: 'ext', color: '#fbbf24' },
        { from: 'FirstClassSeat', to: 'Seat', type: 'ext', color: '#fbbf24' },
        { from: 'SeatMap', to: 'Seat', type: 'agg', color: '#fbbf24' },
        { from: 'Booking', to: 'Seat', type: 'assoc', color: '#fbbf24' },
        { from: 'Booking', to: 'BookingStatus', type: 'assoc', color: '#fbbf24' },
        { from: 'Ticket', to: 'Booking', type: 'assoc', color: '#fbbf24' },
        { from: 'BookingManager', to: 'Booking', type: 'agg', color: '#fbbf24' },
        { from: 'BookingManager', to: 'SeatMap', type: 'agg', color: '#fbbf24' },
        // M4 Payment
        { from: 'Payment', to: 'Payable', type: 'impl', color: '#c084fc' },
        { from: 'Payment', to: 'PaymentStatus', type: 'assoc', color: '#c084fc' },
        { from: 'CreditCardPayment', to: 'Payment', type: 'ext', color: '#c084fc' },
        { from: 'WalletPayment', to: 'Payment', type: 'ext', color: '#c084fc' },
        { from: 'CashPayment', to: 'Payment', type: 'ext', color: '#c084fc' },
        { from: 'CreditCardPayment', to: 'CardNetwork', type: 'dep', color: '#c084fc' },
        { from: 'PaymentManager', to: 'Payment', type: 'agg', color: '#c084fc' },
        { from: 'PaymentManager', to: 'PricingService', type: 'dep', color: '#c084fc' },
        { from: 'PaymentManager', to: 'Invoice', type: 'dep', color: '#c084fc' },
        { from: 'Invoice', to: 'Payment', type: 'assoc', color: '#c084fc' },
        // M4 Storage
        { from: 'FileStorage', to: 'CsvUtil', type: 'dep', color: '#2dd4bf' },
        // M4 Exceptions
        { from: 'FlightNotFoundException', to: 'AirlineException', type: 'ext', color: '#f87171' },
        { from: 'SeatNotAvailableException', to: 'AirlineException', type: 'ext', color: '#f87171' },
        { from: 'BookingNotFoundException', to: 'AirlineException', type: 'ext', color: '#f87171' },
        { from: 'InvalidPassengerException', to: 'AirlineException', type: 'ext', color: '#f87171' },
        { from: 'PaymentFailedException', to: 'AirlineException', type: 'ext', color: '#f87171' },
        { from: 'InsufficientFundsException', to: 'PaymentFailedException', type: 'ext', color: '#f87171' },
        // M5 App
        { from: 'Main', to: 'ReservationSystem', type: 'dep', color: '#60a5fa' },
        { from: 'Main', to: 'MainFrame', type: 'dep', color: '#60a5fa' },
        { from: 'MainFrame', to: 'Navigator', type: 'assoc', color: '#60a5fa' },
        { from: 'Navigator', to: 'Screen', type: 'assoc', color: '#60a5fa' },
        { from: 'MainFrame', to: 'UIPanels', type: 'agg', color: '#60a5fa' },
        { from: 'UIPanels', to: 'UiErrors', type: 'dep', color: '#60a5fa' }
    ];

    // cross-module edges (toggleable for crystal clarity)
    const CROSS_EDGES = [
        { from: 'ReservationSystem', to: 'FlightManager', type: 'agg', color: '#94a3b8' },
        { from: 'ReservationSystem', to: 'UserManager', type: 'agg', color: '#94a3b8' },
        { from: 'ReservationSystem', to: 'BookingManager', type: 'agg', color: '#94a3b8' },
        { from: 'ReservationSystem', to: 'PaymentManager', type: 'agg', color: '#94a3b8' },
        { from: 'Booking', to: 'Flight', type: 'assoc', color: '#fbbf24' },
        { from: 'Booking', to: 'Passenger', type: 'assoc', color: '#fbbf24' },
        { from: 'Payment', to: 'Passenger', type: 'assoc', color: '#c084fc' },
        { from: 'PricingService', to: 'Discountable', type: 'dep', color: '#c084fc' },
        { from: 'CreditCardPayment', to: 'Validator', type: 'dep', color: '#c084fc' },
        { from: 'Invoice', to: 'Booking', type: 'assoc', color: '#c084fc' },
        { from: 'FileStorage', to: 'ReservationSystem', type: 'dep', color: '#2dd4bf' },
        { from: 'FileStorage', to: 'IdGenerator', type: 'dep', color: '#2dd4bf' },
        { from: 'DataSeeder', to: 'ReservationSystem', type: 'dep', color: '#2dd4bf' }
    ];

    function el(tag, attrs, text) {
        const node = document.createElementNS(SVG_NS, tag);
        if (attrs) {
            for (const [k, v] of Object.entries(attrs)) node.setAttribute(k, String(v));
        }
        if (text !== undefined) node.textContent = text;
        return node;
    }

    function measureClassHeight(c) {
        let h = 28; // title
        if (c.stereo) h += 14;
        if (c.fields && c.fields.length) h += 10 + c.fields.length * 16;
        if (c.methods && c.methods.length) h += 10 + c.methods.length * 16;
        if ((!c.fields || !c.fields.length) && (!c.methods || !c.methods.length)) h += 8;
        return h;
    }

    function buildUmlSvg(interactive) {
        const svg = el('svg', {
            viewBox: `0 0 ${CANVAS_W} ${CANVAS_H}`,
            width: CANVAS_W,
            height: CANVAS_H,
            'font-family': '-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif'
        });

        // defs for UML markers
        const defs = el('defs');
        const colors = ['#38bdf8', '#4ade80', '#fbbf24', '#c084fc', '#2dd4bf', '#f87171', '#60a5fa', '#94a3b8'];
        colors.forEach(hex => {
            const safe = hex.slice(1);
            // inheritance / implementation hollow triangle
            const mTri = el('marker', { id: `tri-${safe}`, viewBox: '0 0 12 12', refX: 11, refY: 6, markerWidth: 10, markerHeight: 10, orient: 'auto' });
            mTri.appendChild(el('path', { d: 'M 1 1 L 11 6 L 1 11 Z', fill: '#0b1120', stroke: hex, 'stroke-width': 1.7 }));
            defs.appendChild(mTri);
            // association / dependency open arrow
            const mArr = el('marker', { id: `arr-${safe}`, viewBox: '0 0 10 10', refX: 9, refY: 5, markerWidth: 8, markerHeight: 8, orient: 'auto' });
            mArr.appendChild(el('path', { d: 'M 1 1 L 9 5 L 1 9', fill: 'none', stroke: hex, 'stroke-width': 1.8 }));
            defs.appendChild(mArr);
            // aggregation hollow diamond at start
            const mDia = el('marker', { id: `dia-${safe}`, viewBox: '0 0 14 10', refX: 1, refY: 5, markerWidth: 11, markerHeight: 9, orient: 'auto' });
            mDia.appendChild(el('path', { d: 'M 1 5 L 7 1 L 13 5 L 7 9 Z', fill: '#0b1120', stroke: hex, 'stroke-width': 1.6 }));
            defs.appendChild(mDia);
        });
        svg.appendChild(defs);

        // namespace groups
        const nsGroups = {};
        NAMESPACES.forEach(ns => {
            const g = el('g', { class: 'uml-ns-group', 'data-ns': ns.id });
            g.appendChild(el('rect', {
                x: ns.x, y: ns.y, width: ns.w, height: ns.h, rx: 14,
                fill: '#111a2c', 'fill-opacity': '0.88',
                stroke: ns.color, 'stroke-width': 2, 'stroke-dasharray': '7 4'
            }));
            g.appendChild(el('rect', {
                x: ns.x + 14, y: ns.y - 13, width: ns.title.length * 7.6 + 24, height: 26, rx: 7,
                fill: '#0f172a', stroke: ns.color, 'stroke-width': 1.6
            }));
            g.appendChild(el('text', {
                x: ns.x + 26, y: ns.y + 5, fill: ns.color, 'font-size': 13.5, 'font-weight': 700
            }, ns.title));
            svg.appendChild(g);
            nsGroups[ns.id] = g;
        });

        // compute box geometry map for edge routing
        const boxMap = {};
        CLASSES.forEach(c => {
            const h = measureClassHeight(c);
            boxMap[c.id] = { x: c.x, y: c.y, w: c.w, h, cx: c.x + c.w / 2, cy: c.y + h / 2, ns: c.ns };
        });

        function drawEdge(parent, edge, opacity) {
            const a = boxMap[edge.from];
            const b = boxMap[edge.to];
            if (!a || !b) return;
            const dx = b.cx - a.cx;
            const dy = b.cy - a.cy;

            let x1, y1, x2, y2;
            if (Math.abs(dx) > Math.abs(dy)) {
                x1 = dx > 0 ? a.x + a.w : a.x;
                y1 = a.cy;
                x2 = dx > 0 ? b.x : b.x + b.w;
                y2 = b.cy;
            } else {
                x1 = a.cx;
                y1 = dy > 0 ? a.y + a.h : a.y;
                x2 = b.cx;
                y2 = dy > 0 ? b.y : b.y + b.h;
            }

            const mx = (x1 + x2) / 2;
            const my = (y1 + y2) / 2;
            const d = Math.abs(dx) > Math.abs(dy)
                ? `M ${x1} ${y1} C ${mx} ${y1}, ${mx} ${y2}, ${x2} ${y2}`
                : `M ${x1} ${y1} C ${x1} ${my}, ${x2} ${my}, ${x2} ${y2}`;

            const safe = edge.color.slice(1);
            const attrs = {
                d, fill: 'none', stroke: edge.color, 'stroke-width': opacity < 1 ? 1.8 : 1.7,
                opacity: opacity
            };
            if (edge.type === 'impl' || edge.type === 'dep') attrs['stroke-dasharray'] = '6 4';
            if (edge.type === 'ext' || edge.type === 'impl') attrs['marker-end'] = `url(#tri-${safe})`;
            else if (edge.type === 'agg') {
                attrs['marker-start'] = `url(#dia-${safe})`;
                attrs['marker-end'] = `url(#arr-${safe})`;
            } else {
                attrs['marker-end'] = `url(#arr-${safe})`;
            }
            parent.appendChild(el('path', attrs));
        }

        // draw intra-module edges inside each namespace group
        INTRA_EDGES.forEach(edge => {
            const fromBox = boxMap[edge.from];
            const targetGroup = fromBox ? nsGroups[fromBox.ns] : svg;
            drawEdge(targetGroup, edge, 0.92);
        });

        // draw cross-module edges BEHIND class boxes so connectors never obscure text
        const crossGroup = el('g', { id: interactive ? 'uml-cross-edges' : 'uml-preview-cross-edges' });
        CROSS_EDGES.forEach(edge => drawEdge(crossGroup, edge, 0.42));
        svg.appendChild(crossGroup);

        // render class boxes on top of both intra and cross edges inside a top layer per namespace
        const classTopLayer = el('g', { class: 'uml-classes-layer' });
        svg.appendChild(classTopLayer);
        CLASSES.forEach(c => {
            const box = boxMap[c.id];
            const g = el('g', { class: 'uml-class-box uml-ns-group', 'data-class': c.id, 'data-ns': c.ns });
            const headerH = c.stereo ? 40 : 28;

            g.appendChild(el('rect', {
                x: c.x, y: c.y, width: c.w, height: box.h, rx: 8,
                fill: '#0f172a', stroke: c.color, 'stroke-width': 1.6
            }));
            g.appendChild(el('rect', {
                x: c.x, y: c.y, width: c.w, height: headerH, rx: 8,
                fill: c.color, 'fill-opacity': '0.16'
            }));
            g.appendChild(el('line', {
                x1: c.x, y1: c.y + headerH, x2: c.x + c.w, y2: c.y + headerH,
                stroke: c.color, 'stroke-opacity': '0.45', 'stroke-width': 1
            }));

            let ty = c.y + 15;
            if (c.stereo) {
                g.appendChild(el('text', {
                    x: c.x + c.w / 2, y: ty, 'text-anchor': 'middle',
                    fill: c.color, 'font-size': 10.5, 'font-style': 'italic'
                }, c.stereo));
                ty += 16;
            } else {
                ty = c.y + 19;
            }
            g.appendChild(el('text', {
                x: c.x + c.w / 2, y: ty, 'text-anchor': 'middle',
                fill: '#f8fafc', 'font-size': 12.5, 'font-weight': 700
            }, c.name));

            let cy = c.y + headerH + 14;
            if (c.fields && c.fields.length) {
                c.fields.forEach(f => {
                    g.appendChild(el('text', {
                        x: c.x + 9, y: cy, fill: '#cbd5e1', 'font-size': 10.8,
                        'font-family': '"JetBrains Mono", Consolas, monospace'
                    }, f));
                    cy += 16;
                });
                if (c.methods && c.methods.length) {
                    g.appendChild(el('line', {
                        x1: c.x, y1: cy - 10, x2: c.x + c.w, y2: cy - 10,
                        stroke: '#334155', 'stroke-width': 1
                    }));
                    cy += 4;
                }
            }
            if (c.methods && c.methods.length) {
                c.methods.forEach(m => {
                    g.appendChild(el('text', {
                        x: c.x + 9, y: cy, fill: '#94a3b8', 'font-size': 10.8,
                        'font-family': '"JetBrains Mono", Consolas, monospace'
                    }, m));
                    cy += 16;
                });
            }

            classTopLayer.appendChild(g);
        });

        return svg;
    }

    // ===== PAN & ZOOM ENGINE =====
    let scale = 0.55;
    let tx = 20;
    let ty = 20;
    let dragging = false;
    let dragStartX = 0;
    let dragStartY = 0;
    let dragBaseTx = 0;
    let dragBaseTy = 0;
    let showCrossEdges = true;
    let activeRegion = 'all';

    const modal = document.getElementById('uml-modal');
    const stage = document.getElementById('uml-stage');
    const viewport = document.getElementById('uml-viewport');
    const zoomReadout = document.getElementById('uml-zoom-readout');
    const focusLabel = document.getElementById('uml-focus-label');
    const crossBtn = document.getElementById('uml-cross-btn');
    const previewContainer = document.getElementById('uml-preview-frame');

    function applyTransform(smooth) {
        if (!viewport) return;
        viewport.classList.toggle('smooth', !!smooth);
        viewport.style.transform = `translate(${tx}px, ${ty}px) scale(${scale})`;
        if (zoomReadout) zoomReadout.textContent = `${Math.round(scale * 100)}%`;
    }

    function focusRegion(regionKey, smooth) {
        const reg = REGIONS[regionKey] || REGIONS.all;
        activeRegion = regionKey;
        const rect = stage.getBoundingClientRect();
        const pad = 34;
        const availW = Math.max(300, rect.width - pad * 2);
        const availH = Math.max(240, rect.height - pad * 2);
        scale = Math.min(availW / reg.w, availH / reg.h);
        scale = Math.max(0.28, Math.min(3.5, scale));
        tx = (rect.width - reg.w * scale) / 2 - reg.x * scale;
        ty = (rect.height - reg.h * scale) / 2 - reg.y * scale;
        applyTransform(smooth);

        if (focusLabel) focusLabel.textContent = reg.label;

        // highlight chosen namespace pill & dim unrelated namespaces cleanly
        document.querySelectorAll('.uml-focus-bar .pill-btn').forEach(btn => {
            btn.classList.toggle('active-pill', btn.dataset.focus === regionKey);
        });
        viewport.querySelectorAll('.uml-ns-group').forEach(g => {
            if (regionKey === 'all') {
                g.style.opacity = '1';
            } else {
                g.style.opacity = (g.dataset.ns === regionKey) ? '1' : '0.22';
            }
        });
    }

    function zoomAround(factor, clientX, clientY, smooth) {
        const rect = stage.getBoundingClientRect();
        const px = (clientX !== undefined ? clientX - rect.left : rect.width / 2);
        const py = (clientY !== undefined ? clientY - rect.top : rect.height / 2);
        const newScale = Math.max(0.25, Math.min(4.5, scale * factor));
        const ratio = newScale / scale;
        tx = px - (px - tx) * ratio;
        ty = py - (py - ty) * ratio;
        scale = newScale;
        applyTransform(smooth);
    }

    // expose global handlers for buttons & deck.js
    window.openUmlModal = function (regionKey) {
        if (!modal) return;
        modal.classList.add('open');
        // wait 1 frame so stage has real dimensions
        requestAnimationFrame(() => focusRegion(regionKey || 'all', false));
    };

    window.closeUmlModal = function () {
        if (modal) modal.classList.remove('open');
    };

    window.zoomUml = function (factor) {
        zoomAround(factor, undefined, undefined, true);
    };

    window.fitUml = function () {
        focusRegion('all', true);
    };

    window.resetUml100 = function () {
        const rect = stage.getBoundingClientRect();
        scale = 1.0;
        tx = (rect.width - CANVAS_W) / 2;
        ty = (rect.height - CANVAS_H) / 2;
        applyTransform(true);
    };

    window.focusUmlModule = function (regionKey) {
        focusRegion(regionKey, true);
    };

    window.toggleUmlCrossEdges = function () {
        showCrossEdges = !showCrossEdges;
        const layer = document.getElementById('uml-cross-edges');
        if (layer) layer.style.display = showCrossEdges ? '' : 'none';
        if (crossBtn) crossBtn.textContent = showCrossEdges ? '🔗 Cross-Module Links: ON' : '🔗 Cross-Module Links: OFF';
    };

    // mount vector SVG into both the modal viewport and Slide 3 preview card
    function initUml() {
        if (viewport) {
            viewport.innerHTML = '';
            viewport.appendChild(buildUmlSvg(true));
        }
        if (previewContainer) {
            const previewSvg = buildUmlSvg(false);
            previewSvg.setAttribute('preserveAspectRatio', 'xMidYMid meet');
            previewContainer.insertBefore(previewSvg, previewContainer.firstChild);
        }

        if (stage) {
            stage.addEventListener('wheel', (e) => {
                e.preventDefault();
                const factor = e.deltaY < 0 ? 1.15 : 1 / 1.15;
                zoomAround(factor, e.clientX, e.clientY, false);
            }, { passive: false });

            stage.addEventListener('mousedown', (e) => {
                if (e.button !== 0) return;
                dragging = true;
                stage.classList.add('dragging');
                viewport.classList.remove('smooth');
                dragStartX = e.clientX;
                dragStartY = e.clientY;
                dragBaseTx = tx;
                dragBaseTy = ty;
            });

            window.addEventListener('mousemove', (e) => {
                if (!dragging) return;
                tx = dragBaseTx + (e.clientX - dragStartX);
                ty = dragBaseTy + (e.clientY - dragStartY);
                applyTransform(false);
            });

            window.addEventListener('mouseup', () => {
                if (!dragging) return;
                dragging = false;
                stage.classList.remove('dragging');
            });

            // double click inside stage zooms in cleanly toward pointer
            stage.addEventListener('dblclick', (e) => {
                zoomAround(1.45, e.clientX, e.clientY, true);
            });
        }
    }

    initUml();
})();
