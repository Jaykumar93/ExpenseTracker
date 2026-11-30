# Test checklist (on the phone)

Work through this in order on the Samsung phone after installing the debug APK. Tick items off and note anything odd in `HANDOFF.md`. Nothing here has been run yet.

## 0. Before you start
- [ ] `.\gradlew.bat :app:testDebugUnitTest` passes (108 unit tests).
- [ ] App installs and opens with no crash. Light and dark theme both look right.
- [ ] You know your Android version (Settings, About phone). Note it here: ______

## 1. Onboarding and permissions
- [ ] Three steps appear. "Add manually instead" always works.
- [ ] Allow each permission one at a time: SMS, notification access, quick pop-up (display over other apps), keep running (battery). Each one's chip changes to "On".
- [ ] If notification access or SMS will not turn on: App info, three-dot menu, "Allow restricted settings", then retry.
- [ ] Settings, Battery, Background usage limits: add Tide to "Never sleeping apps".

## 2. Manual entry (no SMS needed)
- [ ] Add expense: number pad works, +50/+100/+500 add up, category and "Paid with" select, an empty amount shows an error and focuses the amount.
- [ ] The expense appears on Home (today list), the gauge water drops, and Activity.
- [ ] Open the payment: change category, add a note, "Leave out of today's allowance" removes it from the gauge, delete asks twice.

## 3. Capture (the main feature)
Use Settings, "Test capture" first, then real messages.
- [ ] Test capture shows the capture card (Swiggy, ₹142). Pick a category, Save: it appears once in Activity.
- [ ] Leave the card alone for 20 seconds: it disappears and the payment waits in "Needs a quick tag".
- [ ] Turn on "Save when sure" in Settings, repeat several times at the same merchant: later ones show the small pill with Undo and save themselves. Undo puts it back to needing a tag.
- [ ] **D-05:** with another app in front (for example Chrome) and the screen on, trigger a test capture. Does the overlay card appear over the other app? Note: ______
- [ ] Same with the phone locked and the Tide app closed (swipe it away). Does a pop-up or a notification still appear? Note: ______
- [ ] Turn off "display over other apps" permission: a heads-up notification with category buttons appears instead, and tapping a category saves it.

## 4. Real bank SMS
- [ ] Make a small real UPI payment (₹1 to a friend or a shop). The bank SMS arrives and one entry appears with the right amount and merchant.
- [ ] If a UPI app notification (GPay, PhonePe, Paytm) also arrives for the same payment, there is still **one** entry, not two.
- [ ] Make two identical small payments within 10 minutes (for example two ₹10 payments): there are **two** entries.
- [ ] OTP and promotional SMS do not create entries.
- [ ] A bank SMS the app cannot read shows under "Couldn't read" with Add by hand and Ignore.
- [ ] Settings, Rescan past messages: no duplicates appear; missing payments are added.

## 5. Learning
- [ ] Tag the same merchant a few times: the next one is guessed and shows "Is this X?" or auto-saves.
- [ ] Tick "Always tag this merchant": the next payment there is tagged automatically.
- [ ] Learned habits screen shows patterns after enough payments (needs about 6 similar ones). Pause and Forget work.

## 6. Budgets and insights
- [ ] Set a category limit (Budgets, tap a category). Spend past 80%: a warning notification arrives once. Past 100%: over-limit state and the "move ₹500" heads-up card.
- [ ] Insights shows the donut, the rhythm heatmap and top places from real data.
- [ ] Rollover switch and the month card look right.

## 7. Outside the app
- [ ] Long-press the app icon: Add expense, Review, Budgets shortcuts work.
- [ ] Add the three widgets (Today, Quick add, Budgets) from the home screen: values match the app and update after a new payment.
- [ ] Add the Quick Settings tile (edit the pull-down panel): tapping it opens Add expense.

## 8. Reliability and privacy
- [ ] Leave the phone idle for a few hours: a payment made now is still captured (or caught by the rescan when you open the app).
- [ ] Restart the phone: capture still works without opening Tide first.
- [ ] Turn on App lock: biometric or screen lock is requested after 30 seconds in the background.
- [ ] Settings, "Keep original message text" is off by default. With it off, the payment detail does not show the SMS text.
- [ ] Export CSV and JSON through the file picker (try Google Drive as the location).

## 9. Accessibility spot check
- [ ] Turn on TalkBack: Home, Add expense and the capture card can be used.
- [ ] Set font size to the largest: no text is cut off.
- [ ] Turn off animations (Developer options): the gauge stops moving but still shows the level.
