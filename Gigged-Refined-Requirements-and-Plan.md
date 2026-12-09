# Gigged: Refined Requirements and Project Plan

**Version:** 0.4
**Status:** Working baseline for a first pilot  
**Source:** Gigged Product & Technical Design Document, version 0.1

This document turns the original vision into a smaller, testable first release. Decisions marked **Proposed default** are recommendations, not settled business or legal decisions.

## 1. Product Goal

Gigged helps event hosts in one launch area find suitable performers, helps performers find relevant event opportunities, and helps artists discover collaborators for bands and events. Users can communicate, agree on booking terms where relevant, and build a track record through completed-booking reviews.

### Pilot promise

- Hosts can discover artist profiles and publish gigs.
- Artists can discover gigs and express interest.
- Anyone can browse approved artist profiles that are opted in to collaboration; signed-in artists can contact one another directly.
- Artists and hosts can share updates and media in a community feed, and follow accounts they want to keep up with.
- Artists can connect to form an ongoing band, collaborate for a one-off event, or find a short-notice fill-in. Event performers are booked separately in the MVP.
- The platform records booking status and reviews.
- The pilot does **not** process payments or guarantee payment, refunds, or escrow protection.

This keeps the pilot contact-first while avoiding a promise of payment protection before payments exist.

### Initial audience

- **Hosts:** people or organisers planning a private, wedding, community, or corporate event.
- **Artists:** individual performers or groups offering live entertainment.
- **Admin:** the project owner, responsible for basic artist approval and content moderation.

**Proposed default:** pilot in one city with two or three artist categories. Choose the city and categories based on where you can personally recruit both sides.

## 2. Scope

### MVP: required for a useful pilot

1. Email/password registration and login for host and artist accounts.
2. Role-protected actions; admin accounts cannot be created through public registration.
3. Artist profile creation and editing, with bio, category/performance role, genres, city, indicative price, sample links, and collaborator preferences including roles sought, styles, location/travel range, and availability.
4. Manual artist approval and a visible verified status controlled by an admin.
5. Host gig creation, editing, closing, and viewing.
6. Public artist discovery and open-gig browsing with category, city, date, and price/budget filters; public collaborator discovery for approved profiles opted in to collaboration.
7. Gig applications, host review of applicants, and access to applicant profiles.
8. Direct artist-to-artist messaging for ongoing band/group formation, one-off event collaboration, and short-notice fill-ins.
9. A single, non-real-time inbox for host/artist gig and application messages alongside artist collaboration conversations.
10. Booking requests with agreed event date, location, and price, plus accept, decline, cancel, expire, and complete actions. Accepting a gig application creates the booking with its artist and event details; the host does not re-enter them.
11. Artist availability blocks and booking conflict checks.
12. One host review per completed booking; public rating and review display.
13. Basic admin tools to approve artists and hide/remove reported content.
14. Responsive web UI, paginated lists, input validation, consistent API errors, and automated tests for booking and collaboration permissions.
15. Basic email notification for a new host/artist inquiry, artist conversation, booking request, and response, if a mail provider is available. The in-app inbox remains the source of truth.
16. A shared, paginated feed for artist updates and host event announcements, with optional local image/video uploads and account follow/unfollow.

### Explicitly out of MVP

- Online payments, deposits, escrow, refunds, payouts, commissions, invoices, and coupons.
- Real-time chat, typing/read indicators, and file sharing in messages.
- Cloud/object media storage; feed images and videos are stored locally for the pilot.
- Recommendations, AI features, semantic search, and automated trust scoring.
- Unified band/group bookings or contracts, shared quotes or payouts, custom packages, subscriptions, boosts, and native mobile apps. Each artist is booked individually in the MVP.
- Nationwide launch, multiple languages, and complex organisation/team accounts.

### Later phases

- **Phase 2:** payment provider integration after payment, cancellation, refund, and legal/compliance rules are defined; real-time chat if pilot usage warrants it; cloud media storage; richer notifications; group profiles or combined bookings if collaboration usage demonstrates a need.

## 3. User Stories and Acceptance Criteria

### Accounts and access

**REQ-01: Register and sign in**  
As a host or artist, I can create an account and sign in so I can use role-specific features.

- Registration requires name, valid email, password, and selected role (HOST or ARTIST).
- Email addresses are unique; passwords are stored using a password-hashing algorithm, never as plain text.
- Invalid input returns field-level errors and does not create an account.
- Public registration cannot create an ADMIN account.
- A signed-in user can sign out; protected actions reject unauthenticated requests.

### Artist catalogue

**REQ-02: Manage artist profile**  
As an artist, I can create and edit my public profile so hosts and other artists can assess whether I fit an event or collaboration.

- Required fields: display name, primary category, city, and short bio.
- Optional fields: genres, indicative starting price in INR, external sample links, instruments/performance roles, and additional details. Musician profiles must identify at least one instrument or performance role.
- Artists can opt in or out of collaborator discovery and specify the roles/instruments they seek, preferred genres/styles, location or travel range, availability, and a short collaboration note.
- Only the profile owner can edit it.
- A profile is not shown in public discovery until it meets required-field validation and passes the configured approval rule.
- The UI labels price as indicative and explains that final terms are agreed directly.

**REQ-03: Verify an artist**  
As an admin, I can approve or reject an artist profile and record the decision.

- Only admins can change approval status.
- The public profile shows a verified badge only after approval.
- Rejected profiles are not returned in public discovery; the artist can see the decision and update the profile.

### Gigs and discovery

**REQ-04: Publish a gig**  
As a host, I can publish an event brief so relevant artists can find it.

- Required fields: title, event type, category needed, event date, city, and description.
- Budget is optional but, when supplied, minimum must not exceed maximum; currency is INR for the pilot.
- A gig must have a future event date to be published.
- Only its host can edit or close it.
- Closed, filled, or expired gigs do not appear in the default open-gig results.

**REQ-05: Discover artists and gigs**  
As a host or artist, I can browse public profiles and open gigs and narrow results using filters.

- Artist filters: category, city, indicative price range, and event date.
- Gig filters: category, city, event date range, and budget range.
- Artist collaborators are browsable without sign-in, but only approved profiles that opted in appear. Contact details remain private.
- Filters can be combined; results are paginated and have a stable default sort.
- Empty results show a useful empty state rather than an error.
- Public browsing does not reveal private email addresses or phone numbers.

**REQ-06: Find artist collaborators**

As a visitor, I can browse opted-in artist collaborators; as an artist, I can search those profiles to find people for a band, event, or short-notice fill-in.

- Anyone can browse approved artist profiles that opted in to collaboration; only authenticated ARTIST accounts can start a direct message.
- Search filters include role/instrument sought, genre/style, location or travel range, and availability/date when supplied.
- Results include public profile details relevant to collaboration, including performance roles, genres, city, sample links, and collaboration note; private contact details are never exposed.
- Artists can update their collaboration opt-in setting at any time; opted-out profiles no longer appear in collaborator discovery.

**REQ-07: Message an artist collaborator**

As a signed-in artist, I can directly message an opted-in artist to explore working together.

- Both sender and recipient must be authenticated ARTIST accounts; the recipient must have an approved profile and remain opted in to collaboration.
- The first message identifies the purpose: ongoing band/group, one-off event, or short-notice fill-in. It may include the role sought, style, proposed date, location, and travel expectations.
- Sending the first message creates a private asynchronous conversation immediately; no separate recipient acceptance is required before messaging.
- Artist collaboration and host/artist gig conversations are available from the same inbox; their underlying conversation context and permissions remain distinct.
- Only the two artists and admins with a moderation need can access the conversation. Existing participants can continue the thread even if the recipient later opts out of new discovery.
- Collaboration messaging is not a booking, employment agreement, payment promise, group profile, or shared contract. For an event, each artist is booked separately through the normal host/artist booking flow.

**REQ-08: Apply to a gig**

As an artist, I can submit one application to an open gig and optionally include a quote and note.

- Only an artist with a visible profile can apply.
- An artist cannot submit duplicate active applications to the same gig.
- The artist can withdraw an application until the host has acted on it.
- Only the gig's host can view and update its applications.
- Accepting an application creates a `REQUESTED` booking using the applicant, gig date, city, and quoted price; it does not silently create a confirmed booking.
- Only one applicant can be accepted for a gig. Applicant cards provide the host with a profile action and a direct message action.

### Contact and booking

**REQ-09: Contact and exchange booking terms**

As a host or artist, I can start an inquiry and exchange messages about a potential event booking.

- A signed-in host can contact an artist; a signed-in artist can contact a gig's host. Artist-to-artist messages use REQ-07 and a separate collaboration context.
- Hosts can message artists from the inbox or an application card; artists can message the host from their application card. There is no separate inquiries screen.
- The inbox lists host/artist gig conversations and artist collaboration threads together.
- Only the two participants and admins with a moderation need can access the thread.
- Messages are plain text with a documented maximum length; links are treated as untrusted input.
- The MVP thread is asynchronous, not real-time. Contact details remain private unless a user chooses to share them.

**REQ-10: Request and manage a booking**

As a host, I can request an artist for a specific event; as an artist, I can accept or decline that request.

- A request records artist, host, event date, location, agreed/proposed price, currency, and created/updated timestamps.
- Both direct requests and accepted gig applications use the same booking record and rules.
- The artist can accept or decline a pending request. The host can cancel a pending request.
- Either participant can request cancellation after acceptance; the other participant is notified and the outcome is recorded. The pilot does not calculate a refund.
- The host can mark an accepted booking complete after the event. The artist can confirm completion or report a problem; admin can resolve the recorded status for the pilot.
- Every status change is authorized, validated, and timestamped.

**MVP booking statuses:** `REQUESTED`, `ACCEPTED`, `DECLINED`, `CANCELLED`, `EXPIRED`, `COMPLETED`.

- `REQUESTED` can become `ACCEPTED`, `DECLINED`, `CANCELLED`, or `EXPIRED`.
- `ACCEPTED` can become `CANCELLED` or `COMPLETED`.
- Terminal states cannot be reopened through ordinary user actions.
- `PAID`, `REFUNDED`, and `DISPUTED` are deferred until payment and support policies exist. `REVIEWED` is represented by a separate review record, not a booking status.

**REQ-11: Prevent date conflicts**

As an artist, I cannot accept overlapping bookings or accept a booking on a blocked date.

- The MVP treats an event date as a whole-day commitment; event times and multi-day events are deferred.
- An accepted booking cannot overlap another accepted booking for the same artist on that date.
- The conflict check happens atomically when accepting, so two simultaneous requests cannot both be accepted.
- Pending requests do not reserve a date, but the artist is shown any pending requests for that date.

**REQ-12: Manage availability**

As an artist, I can block and unblock dates I am unavailable.

- Artists can only change their own availability.
- A date with an accepted booking cannot be blocked.
- A blocked date cannot be accepted for a new booking.

### Reviews and moderation

**REQ-13: Review a completed booking**

As the host, I can review the artist after a completed booking.

- Only the host on a completed booking can submit a review.
- A booking can have at most one host review; rating must be an integer from 1 to 5.
- Reviews may be edited for a short configurable period, but cannot be duplicated. **Proposed default:** allow editing for 48 hours after submission.
- Artist replies and two-sided reviews are deferred.

**REQ-14: Report and moderate content**

As a user, I can report a profile, gig, or message; as an admin, I can review the report and hide content.

- Reports record reporter, target, reason, timestamp, and resolution.
- Only admins can hide content or change a report's resolution.
- Moderation actions are recorded for audit; hidden content is not returned publicly.
- A report is not an automatic finding of wrongdoing.

### Community feed and follows

**REQ-15: Share in the community feed**

As an artist or host, I can publish updates that other Gigged members can discover.

- Signed-in hosts and artists can view a shared, newest-first feed and filter it to accounts they follow.
- Artists can post performance and collaboration updates; hosts can also post event announcements with an event date.
- A post may contain a caption, supported media, or both; a post with neither is rejected. Event announcements require text and a valid event date.
- Posts accept JPEG/PNG images up to 5 MB or MP4/WebM videos up to 25 MB, stored in the configured local media directory. Media is validated server-side and served through `/media/`.
- Authors can delete their own posts; feed lists are paginated.
- A new or empty feed shows clearly labeled fictional sample posts and links to artist discovery; samples are never stored as member posts.

**REQ-17: Explore suggested artists**

As a host or artist, I can explore public artist profiles suggested from my profile or an open gig.

- Recommendations use real, visible artist profiles only and rank matching city, category, and style above other profiles.
- Hosts with no open gig and artists without a profile can still browse the public artist catalogue.
- Members can open a suggested artist's profile and reviews.

**REQ-16: Follow a member**

As a host or artist, I can follow and unfollow another host or artist.

- A member cannot follow their own account.
- Follow actions are idempotent and only expose accounts' published feed posts, not private account details.
- Members can view follower/following counts and browse paginated lists without exposing private account details.
- The Following feed contains posts from accounts the current user follows.

## 4. Core Product Rules and Data Notes

- One account has one role in the MVP. Keep the model extensible for a future user to hold both HOST and ARTIST roles, but do not build role switching now.
- Artist collaboration is separate from the booking lifecycle. Sending an artist-to-artist message opens a conversation directly and must not reserve availability or create a booking.
- Host/artist gig messages and artist collaboration messages appear in one inbox while retaining separate conversation authorization and context.
- Conversations must identify their participants and context rather than assuming every conversation is strictly between one host and one artist. MVP conversations have exactly two participants and are either a host/artist inquiry or an artist collaboration thread.
- Use separate application and booking records: an application expresses interest; a booking represents a specific agreement with event terms.
- Store money as integer minor units (paise) or a decimal type with explicit precision, never floating point. Store currency explicitly, even though the pilot uses INR.
- Keep an audit trail for booking status changes and admin moderation actions.
- Enforce profile approval/opt-in visibility, conversation participation, and ownership in the database/service layer as well as in the UI.
- Do not expose password hashes, private contact details, moderation notes, or payment secrets through public API responses.
- Recommended core entities: User, ArtistProfile, ArtistCollaborationPreferences, Gig, GigApplication, AvailabilityBlock, Booking, Conversation, ConversationParticipant, Message, FeedPost, UserFollow, Review, Report, and BookingStatusHistory. Conversation context and participant membership must be checked on every message read/write. Payment is not needed until its phase begins.

## 5. Technical Baseline

Retain the proposed stack unless the existing repository gives a strong reason to change it:

- Backend: Java and Spring Boot, organized as a modular monolith by domain.
- Persistence: PostgreSQL with Flyway from the beginning of persistent schema work. H2 may remain useful for fast tests, but should not be the only database used to validate migrations and query behavior.
- Frontend: React responsive web app.
- API: REST endpoints, request/response DTOs, bean validation, centralized error responses, and OpenAPI documentation.
- Security: Spring Security, BCrypt or equivalent password hashing, role and ownership checks. Choose a safe token/session approach before implementation; do not store long-lived credentials in browser local storage.
- Testing: JUnit 5, Mockito, Spring Boot integration tests, and frontend tests for core forms/flows.
- Delivery: GitHub Actions to build and test. Add a simple staging deployment before inviting pilot users.

Keep the code layered within a small number of cohesive modules. Do not create a separate controller/service/repository/entity package for every concept before there is real complexity; clear ownership and testable boundaries matter more than package count.

## 6. Non-Functional Requirements

- **Security:** validate all inputs; authorize every write and private read by role, ownership, and conversation participation; rate-limit login and message/report endpoints where practical; never commit secrets.
- **Privacy:** expose only public profile fields; provide a way to deactivate an account and document what data is retained. Get qualified advice before processing payments or collecting identity documents.
- **Reliability:** booking acceptance and date-conflict checks are transactional; repeated requests must not create duplicate applications, bookings, or reviews.
- **Performance:** paginate all browsable lists. For the pilot, target a p95 API response below 1 second for ordinary list/detail requests under 50 concurrent users, excluding external services.
- **Accessibility and device support:** core flows usable on current mobile and desktop browsers; forms have labels, keyboard access, and readable validation feedback.
- **Operations:** health endpoint, structured application logs, error logging without passwords/tokens/private message contents, and database backup plan before pilot.
- **Testing:** automated coverage for authorization, state transitions, date conflicts (including concurrent acceptance), public collaborator visibility, profile opt-out, artist-only direct messaging, private conversation membership, one-review-per-booking rules, application-linked messaging, and feed/follow/media permissions.

## 7. Delivery Plan

Use two-week iterations as a planning rhythm, not a promise of fixed completion dates for a solo project. Each sprint should end with a working, demonstrable slice.

| Sprint | Outcome | Main work | Exit check |
|---|---|---|---|
| 0. Baseline | Reliable development foundation | Inspect current signup implementation; document current behavior; run build/tests; configure PostgreSQL and Flyway; CI build/test | A clean checkout can start locally, apply migrations, and pass CI |
| 1. Accounts | Host and artist can access the app safely | Registration, login/logout, password hashing, role/ownership authorization, React auth screens | Tests prove duplicate email rejection, role restrictions, and protected routes |
| 2. Artist catalogue | Approved artist profiles are browsable and collaboration-ready | Profile create/edit, performance roles/instruments, genres/styles, roles sought, location/travel range, availability, collaboration opt-in, public detail page, admin approval workflow | Artist owns edits; unapproved or opted-out profiles are absent from collaborator discovery |
| 3. Gigs | Hosts can publish real opportunities | Gig create/edit/close, gig detail/list, application submission and host applicant view | Host ownership and duplicate-application rules pass |
| 4. Discovery and contact | Hosts find artists; artists find gigs and collaborators | Search/filter/pagination, public collaborator listings, unified host/artist inbox, direct artist messaging, shared feed and follows, basic email alerts if configured | Visitors can browse opted-in collaborators; members can share and follow; private threads are visible only to participants |
| 5. Booking and availability | Agreement is recorded without payment | Application-derived booking creation, booking status transitions, availability blocks, conflict protection | Accepting one application creates one booking with the gig and artist details; state-machine and concurrent date-conflict tests pass |
| 6. Trust and pilot readiness | Users can build trust and admin can moderate | Completion, reviews, reports, moderation, mobile/accessibility pass, staging deployment | End-to-end host and artist journeys pass; backup and support process documented |
| Pilot | Validate demand before expanding | Recruit artists and hosts in one city; observe real use; collect feedback; fix friction | Review conversion, response, booking, and cancellation data before adding Phase 2 |

### Suggested pilot measures

Track these from the first pilot, even if the sample is small:

- Number of approved, active artist profiles and open gigs.
- Search-to-inquiry and application-to-booking conversion.
- Median time to first response to an inquiry or application.
- Collaborator profile views/searches, artist-to-artist conversations started, response rate, and collaborations that proceed to separate event bookings.
- Percentage of accepted bookings completed, cancelled, or expired.
- Profile and gig completion rates; most common abandonment point.
- User-reported trust, confusing steps, and off-platform contact/payment issues.

Set numerical success thresholds after recruiting the first cohort; otherwise early targets risk measuring recruitment capacity rather than product usefulness.

## 8. Proposed Defaults and Decisions to Confirm

1. **Launch geography:** one city and a few categories. Confirm based on your personal network and available pilot users.
2. **Payment:** no in-app payment in the pilot; clearly disclose that Gigged does not hold funds or mediate refunds.
3. **Contact:** keep contact inside private asynchronous threads by default; users may voluntarily share contact details. Artist messaging is direct between signed-in artists, with no request-accept step.
4. **Collaboration visibility:** approved artist profiles are publicly browsable only when the artist explicitly enables "open to collaboration". Signing in as an ARTIST is required to send a message.
5. **Chat:** basic asynchronous messages are MVP; WebSocket/real-time chat is deferred.
6. **Account roles:** one role per account for MVP; dual-role accounts later.
7. **Verification:** manual admin approval based on profile completeness and sample links; do not collect government ID in the first version without a clear need and privacy process.
8. **Availability:** whole-day availability and one-day events for MVP; add event times and multi-day bookings when user evidence requires them.
9. **Completion and cancellation:** define the exact confirmation window and what happens when one party disagrees before pilot. No refund percentage is needed until payments exist.
10. **Email verification:** decide whether to require verified email before posting/contacting; do not block pilot flows without a working delivery path.
11. **Legal and privacy:** before a public pilot, publish basic terms/privacy information and obtain appropriate advice for India-specific data protection, consumer, tax, and payment obligations. This plan is not legal advice.

## 9. Definition of Done

A feature is done when:

- Its acceptance criteria are met and role/ownership behavior is tested.
- Backend validation and UI error, loading, empty, and success states are present.
- Relevant unit/integration tests pass and CI is green.
- API documentation and user-facing behavior agree.
- No secrets or private data are exposed in logs or responses.
- The feature is deployed to staging and demonstrated through its end-to-end user journey.
