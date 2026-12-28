# 08: Hourly background refresh

**Spec:** `.scratch/weather-app-v1/spec.md`

**What to build:** Widgets refresh about once an hour without the app being opened. This is the project's main technical risk, because Samsung's battery management may delay it.

**Blocked by:** 07

**Status:** ready-for-agent

- [ ] A background refresh is scheduled about hourly while at least one widget exists, and stops when none do
- [ ] Each widget location is fetched once per refresh, however many widgets use it
- [ ] Refreshing continues after the phone restarts, without opening the app
- [ ] A failed refresh keeps the last forecast
- [ ] Widgets are redrawn on schedule even without a network connection
- [ ] Refresh times are recorded on the device in a way that can be inspected during development, with nothing sent anywhere
- [ ] An overnight run on the S23, not charging, is recorded in this ticket's comments, with any Samsung battery setting that was needed
