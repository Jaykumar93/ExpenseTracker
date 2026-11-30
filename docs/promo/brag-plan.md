# Tide promo: plan and storyboard

Made with the brag-slim workflow (latent-spaces/brag, MIT). Landscape 1920x1080, 30 fps, 20.0 s (600 frames), tone `app-store` with a touch of `default` playful.

## The angle
You paid. Tide noticed. The payment message turns into a one-tap card, and Tide quietly learns your habits. It is a calm, private, free Android app: no server, no ads, no account needed.

## Rubric
- What is it: a personal expense tracker for Android that notices bank SMS and UPI alerts you allow and asks for a category in one tap.
- Who is it for: people in India who pay by UPI and do not want to type every expense.
- What sets it apart: it notices payments for you, learns habits, works with no account, and keeps everything on the phone.
- Visual hook: a payment text sliding in, then the headline "You paid. Tide noticed."
- Real UI shown: the design prototype's capture card, saved pill, review queue, add expense pad, budgets and insights. All amounts and merchants are the prototype's own placeholder data. No real payments, names or emails appear anywhere.
- Caption: see `share-copy.txt`.

## Beat grid
120 BPM, beat 0.5 s, bar 2 s. Every cut, text entrance and simulated tap sits on a beat. Music and effects share the same grid.

## Storyboard
| Time | Beat | On screen | Sound |
|---|---|---|---|
| 0.0 to 2.0 | bar 1 | A bank-style SMS (placeholder: "Rs.142.00 ... SWIGGY") slides up. "You paid." at 0.1 s, "Tide noticed." at 1.0 s. | message chime, soft kick from 1.0 s |
| 2.0 to 6.0 | bars 2-3 | Phone slides in with the capture card over another app. "One tap to tag it." at 2.5 s, "A small card pops up over any app." at 3.0 s. Tap on Save as Food at 4.5 s, then the saved pill. | whoosh on 2.0, tap ding on 4.5 |
| 6.0 to 10.0 | bars 4-5 | Review queue (tap on Confirm Food at 7.0 s), then Learned habits at 8.0 s. "It learns your habits." then "Lunch on weekdays. The metro in the morning." | pluck arpeggio starts, ding on 7.0 |
| 10.0 to 14.0 | bars 6-7 | Add expense pad: 1, 2, 4, 0 typed on the beats into "₹1,240". "Add one from anywhere." "Shake. Tap the bubble. Tap the back." Chips: "Split with friends" at 12.0 s, "Spread a monthly bill" at 12.75 s. | four ascending pings (E G A C) |
| 14.0 to 17.0 | bar 8 and half | Budgets, then Insights at 15.5 s. "See where it goes." "Budgets, pace, insights." Phone exits right. | whoosh on 14.0 and 17.0 |
| 17.0 to 20.0 | bars 9-10 | End card: logo, "Tide.", "Your money, on your phone." at 17.5 s, "No server. No ads. Free." at 18.0 s. Held to the end. | closing C add9 swell, fade out |

## Reading times
Every line stays fully on screen for at least 0.3 s per word after it settles. Scene changes use a quick dip (old screen out in 0.15 s, new screen in over 0.2 s) so two busy layouts never sit on top of each other.

## Notes
- The "Add expense" amount, the split chip and the spread chip show features. The split and spread controls were added to the real app after the design prototype, so those two chips are labels, not prototype screens.
- The screens are the design prototype (`design/tide-app.html`), which the app follows closely. Newer parts of the app (Quick add triggers, accounts and profile, split, spread) are described in the text, not drawn.
- Poster: the settled frame at 5.5 s (saved pill with "One tap to tag it."), baked in as frame 0 of the video, replacing it so duration and audio sync are unchanged.
- Tools used, all local: FFmpeg 9.1, headless Chrome through puppeteer-core, Python with numpy for the soundtrack. Nothing is sent anywhere.
