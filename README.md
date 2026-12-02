# Tide

**An expense tracker for Android that notices your payments, so you don't have to type them.**

[![Tide promo, a 20-second video](docs/promo/tide-promo.gif)](docs/promo/tide-promo.mp4)

[Watch the 20-second video (mp4)](docs/promo/tide-promo.mp4)

### Download for Android

**[Download Tide 0.3.1 (APK, 14 MB)](downloads/Tide-0.3.1.apk?raw=true)**

For Android 8 or newer. Open this page on your phone, tap the link, and follow [Get Tide on your phone](#get-tide-on-your-phone). It is free and has no ads.

## What is Tide?
Tide is a free app for Android phones that keeps track of what you spend. When you pay for something, your bank sends you a text message (an SMS), or your payment app (like GPay or PhonePe) shows an alert. Tide reads those, and a small card pops up so you can say what it was in one tap: food, travel, bills.

It learns your habits, so after a while it guesses for you. A picture of a water level on the first screen shows how much of today's spending allowance is left. Everything stays on your phone. There is no Tide server, no ads and no sign-up needed.

Tide is made for India: UPI payments and Indian bank messages (HDFC wording first).

## Tide in a minute
1. You pay for lunch with UPI. Your bank sends a message: "Rs.142 debited to SWIGGY".
2. Tide notices it and shows a small card over whatever you are doing: "Swiggy, ₹142. Swiggy is usually Food."
3. You tap **Save as Food**. That's it. If you ignore the card, the payment waits in a list for later.
4. Next time, Tide already knows. If it is very sure, it saves the payment by itself and gives you an **Undo** button.
5. Paid cash? Open the quick-add card from anywhere (a floating button, or just shake the phone) and type the amount.

## See it
These pictures come from the **design prototype**, a clickable mock-up with made-up sample payments (no real data). The app follows it closely. Some features were added in the app after the design was drawn: the Quick add ways to open the card, accounts and profile, splitting a payment and spreading a payment across days.

<img src="docs/screenshots/ui-overview.png" alt="Overview of the Tide screens" width="100%">

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/home.png" alt="Home" width="220"><br><b>Home</b><br>How much of today is left</td>
    <td align="center" width="33%"><img src="docs/screenshots/capture-card.png" alt="Capture card" width="220"><br><b>Capture card</b><br>Pops up when a payment arrives</td>
    <td align="center" width="33%"><img src="docs/screenshots/add-expense.png" alt="Add expense" width="220"><br><b>Add expense</b><br>Type an amount by hand</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/activity.png" alt="Activity" width="220"><br><b>Activity</b><br>Every payment, with search</td>
    <td align="center"><img src="docs/screenshots/review-queue.png" alt="Review queue" width="220"><br><b>Review queue</b><br>Guesses to confirm</td>
    <td align="center"><img src="docs/screenshots/auto-saved-pill.png" alt="Auto-saved pill" width="220"><br><b>Auto-saved</b><br>Saves itself, with Undo</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/budgets.png" alt="Budgets" width="220"><br><b>Budgets</b><br>A limit for each category</td>
    <td align="center"><img src="docs/screenshots/insights.png" alt="Insights" width="220"><br><b>Insights</b><br>Where your money goes</td>
    <td align="center"><img src="docs/screenshots/limit-alerts.png" alt="Limit alerts" width="220"><br><b>Limit alerts</b><br>A gentle heads-up at 80 percent</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/payment-detail.png" alt="Payment detail" width="220"><br><b>Payment detail</b><br>Edit, add a note, delete</td>
    <td align="center"><img src="docs/screenshots/learned-habits.png" alt="Learned habits" width="220"><br><b>Learned habits</b><br>What Tide has learned</td>
    <td align="center"><img src="docs/screenshots/categories.png" alt="Categories" width="220"><br><b>Categories</b><br>Limits and merchant names</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/settings.png" alt="Settings" width="220"><br><b>Settings</b><br>Capture, privacy, backup</td>
    <td align="center"><img src="docs/screenshots/onboarding.png" alt="Onboarding" width="220"><br><b>First run</b><br>Every permission is optional</td>
    <td align="center"><img src="docs/screenshots/home-empty.png" alt="Empty Home" width="220"><br><b>Fresh start</b><br>What you see on day one</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/notification-fallback.png" alt="Notification fallback" width="220"><br><b>Notification</b><br>If the pop-up is switched off</td>
    <td align="center"><img src="docs/screenshots/widgets.png" alt="Widgets" width="220"><br><b>Widgets</b><br>On your home screen</td>
    <td align="center"><img src="docs/screenshots/tile-and-shortcuts.png" alt="Tile and shortcuts" width="220"><br><b>Tile and shortcuts</b><br>One swipe from anywhere</td>
  </tr>
</table>

## What Tide can do for you
The bottom bar has **Home**, **Activity**, a **+** button (add an expense), **Budgets** and **Insights**. **Settings** is the cog at the top right of Home.

**Know where you stand**
- See how much of **today** is left on the water-level gauge, with the last 7 days and a month summary. *(Home)*
- See where your money goes by category and by weekday. *(Insights)*
- Set a limit for each category and get a warning at 80 percent and when you go over. *(Budgets, then tap a category)*

**Capture payments without typing**
- Bank messages and UPI app alerts are noticed automatically. One payment never shows up twice. *(Settings, Capture)*
- Tide learns your habits and guesses categories. See and edit what it learned. *(Settings, Learned habits)*
- Payments Tide could not read wait in a "Couldn't read" list, so nothing is lost. *(Home and Activity)*

**Add an expense by hand, from anywhere**
- Tap **+** in the app, or open the small quick-add card from any app using a floating button, a shake, a double tap on the back (experimental), the Quick Settings tile or a shortcut. *(Settings, Quick add)*
- Add an optional note to any expense.

**Group payments and big bills**
- **Split a payment:** paid for a group dinner? Say how many people, and only your share counts. The rest shows as "Owed to you" on Home. *(The card's "Paid for a group?" row, or the payment's screen)*
- **Spread a payment across days:** an internet bill covers a month, and a big grocery run lasts two weeks. Spread it over this month or the next 7, 15 or 30 days so one day isn't wrecked. *(Capture card, quick-add card, payment screen)*

**Your account and your data**
- **Account (optional):** sign in with email and password or with Google, fill in a short profile (name, birth date, phone, city, income) and sign out any time. *(Settings, Account)*
- **Backup and export:** save your payments as a CSV or a backup file. *(Settings, Data)*
- **App lock:** ask for your fingerprint or screen lock to open Tide. *(Settings, Privacy)*
- **Widgets, a Quick Settings tile and app shortcuts** for one-tap access.

## Get Tide on your phone
You need an **Android phone, version 8 or newer**. Tide is not on the Google Play Store. It comes as an **APK**, which is an installer file ending in `.apk`.

1. **Get the APK.** [Download Tide 0.3.1](downloads/Tide-0.3.1.apk?raw=true) (14 MB), or ask the person who shared Tide with you for the file. If you want to check the file is untouched, its SHA-256 fingerprint is in [downloads/SHA256SUMS.txt](downloads/SHA256SUMS.txt). (If you build apps yourself, see [docs/DEVELOPING.md](docs/DEVELOPING.md).)
2. **Open the file on your phone.** Android will say it can't install apps from this source. Tap **Settings** and allow installs from the app you used to open the file (your browser or Files app). Then go back and tap **Install**. If Play Protect warns you, choose **Install anyway**.
3. **Open Tide.** You will see a welcome screen. You can create an account, sign in with Google, or tap **Continue without an account**.
4. **First-run screens.** Tide asks for a few permissions. **Every one is optional**, and you can always type expenses by hand:
   - **Read messages (SMS):** so Tide can notice bank payment messages.
   - **Notification access:** so Tide can read payment alerts from GPay, PhonePe and Paytm.
   - **Display over other apps:** so the small card can pop up over whatever you are doing. (Developers call this an "overlay".)
   - **Notifications:** so Tide can warn you about budgets.
   - **Run in background:** so your phone doesn't put Tide to sleep.
5. **Android 13 or newer?** If a switch is greyed out, open Android **Settings, Apps, Tide**, tap the three dots at the top right and choose **Allow restricted settings**. Then try again.
6. **Battery settings.** Phones sometimes stop apps to save battery. On **Samsung**, add Tide to "Never sleeping apps" (Settings, Battery, Background usage limits). On **Motorola**, set Tide to "Not optimised" in battery settings. Tide also catches up on missed payments each time you open it.

## Your first five minutes
- [ ] Tap **+** and add an expense. Watch the water level on Home drop.
- [ ] Open **Settings, Test capture**. A pretend ₹142 Swiggy payment appears, so you can try the card. You can delete it afterwards from **Activity**.
- [ ] Open **Settings, Quick add** and turn on the **floating button** or **shake to add**. Then try it from another app.
- [ ] Open **Budgets**, tap a category and set a limit.
- [ ] Try **Paid for a group?** on a card, or **Spread across days?** for a monthly bill.

## Your privacy in plain words
- **Your data stays on your phone.** Your payments live in Tide's private storage on the phone. No other app can read them. Tide has no server and no ads, and it does not even ask Android for permission to use the Internet.
- **Messages:** Tide does not keep the text of your messages unless you turn on "Keep original message text". It never keeps one-time passwords (OTPs). It drops them.
- **Optional Google backup:** Android can copy Tide's data into **your own Google account's backup** (the same backup your phone already uses), about once a day on Wi-Fi while charging. This only works if backup is turned on in your phone's settings. It is the only copy outside your phone, and it belongs to you. It includes your account details and a scrambled form of your password, never the password itself.
- **Your account does not lock your payments.** Signing in puts your name in the app. It does not protect your data. To stop others opening Tide, turn on **App lock** (Settings, Privacy).
- **Take your data with you.** Settings, Data lets you save your payments as a CSV file (for spreadsheets) or a backup file.
- **Delete it all.** In Android Settings, open Apps, Tide, Storage, then **Clear data**.

## Questions people ask
**Is it free?** Yes. There are no payments, ads or subscriptions.

**Does it work on iPhone?** No. Tide is for Android only. iPhones don't let apps read your messages.

**Why does it need to read my messages?** Your bank's payment texts are how Tide knows you paid. If you say no, Tide still works. You just add expenses by hand.

**Can it see my OTPs?** Tide ignores one-time-password messages and never saves their text.

**How do I stop it?** In Tide, open Settings, Capture and switch off "Read payment SMS" and "Notification access". Or remove the permissions in Android settings, or uninstall.

**The pop-up card is not showing.** Tide needs "Display over other apps" (Settings, Quick pop-up). Without it you get a notification with category buttons instead.

**Shake opens it by accident.** Go to Settings, Quick add, and set **Shake strength** to Hard, or turn shake off.

**I forgot my password.** Tide has no server, so it can't email you a reset link. On the sign-in screen tap **Forgot password?** to remove the account from the phone. Your payments, budgets and habits stay. If you connected Google, you can use **Continue with Google** instead.

**Can I sign in with email and Google?** Yes. Sign in with email first, then connect Google in Settings, Account, Profile. It has to be the same email address.

**Can I share Tide with friends?** Yes, send them the APK file. Everyone's payments stay on their own phone. Google sign-in only works for people the app's owner has added in Google's setup, so friends should use email or skip sign-in.

**How do I move to a new phone?** Android's Google backup may bring your data back when you set up a new phone with the same Google account, but this is not guaranteed for apps installed from a file. Tide can save a backup file, but it has no "restore from file" button yet.

**Why is there a second Tide icon called "Tide quick add"?** It opens the quick-add card directly. Some phones let you pick an app for a gesture or button, and this lets you pick it. Your phone's own gestures (such as Moto's) can't be taken over by an app. Some launchers hide the second icon. It is optional.

**How do I delete everything?** See "Your privacy in plain words" above. Deleting your account in Tide removes only the account and profile, not the payments.

## Honest status
Tide is a personal project and still young.

**Tried on a real phone** (a Motorola Edge 50 Neo on Android 16): installing, permissions, Test capture, the card appearing over other apps, confirming a guess, the floating button, shake to add, the quick-add card with a note, closing it by tapping outside or pressing Back, and signing in with Google.

**Not tried on a real phone yet:** creating an email account and signing out and in, spreading a payment across days, splitting a real payment, double tap on the back (experimental and still being tuned), the Quick Settings tile, widgets, app lock, exporting, and that the Google backup actually runs.

**Still to do:** testing with real UPI payments and real bank messages (so far only HDFC-style wording is covered), bundling the app's fonts, and a properly signed release.

**Not planned:** a Google Play Store version (Google restricts apps that read SMS there) and an iPhone version.

## For developers
Building, testing, project structure and setup notes are in **[docs/DEVELOPING.md](docs/DEVELOPING.md)**. More: [Google sign-in setup](docs/GOOGLE_SIGNIN.md), [decisions and why](docs/DECISIONS.md), [architecture](docs/ARCHITECTURE.md), [design rules](docs/DESIGN.md), [phone test checklist](docs/TEST_CHECKLIST.md) and the clickable [design prototype](design/tide-app.html).
