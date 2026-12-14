const STORAGE_KEY = "learnsphere-eduflow-demo-v1";
const pageTitles = {
  discover: "Discover",
  learning: "My learning",
  quizzes: "Quizzes",
  assignments: "Assignments",
  certificates: "Certificates",
  instructor: "Instructor studio",
  admin: "Admin dashboard",
  messages: "Messages",
};

const initialState = {
  role: "student",
  page: "discover",
  category: "All",
  search: "",
  customCourses: [],
  activeConversation: 0,
  users: [
    { id: "u-student", name: "Alex Morgan", email: "alex@example.test", role: "student", status: "active", bio: "Curious about design and data." },
    { id: "u-instructor", name: "Maya Chen", email: "maya@example.test", role: "instructor", status: "active", bio: "Product designer and educator." },
    { id: "u-admin", name: "Jordan Lee", email: "jordan@example.test", role: "admin", status: "active", bio: "EduFlow community administrator." },
  ],
  enrollments: [
    { courseId: "c02", progress: 64, lastLesson: "Asynchronous JavaScript" },
    { courseId: "c05", progress: 28, lastLesson: "Cleaning messy data" },
  ],
  payments: [
    { id: "pay-1042", courseId: "c02", date: "Oct 18, 2025", amount: 69.99, status: "Paid" },
    { id: "pay-1038", courseId: "c05", date: "Oct 12, 2025", amount: 89.99, status: "Paid" },
  ],
  refunds: [],
  submissions: [
    { title: "Dashboard redesign", courseId: "c01", due: "Oct 29, 2025", status: "In review", submitted: "Oct 24, 2025" },
    { title: "Data storytelling project", courseId: "c05", due: "Nov 03, 2025", status: "Not started", submitted: "" },
  ],
  certificates: [
    { courseId: "c06", issued: "Oct 08, 2025", verificationId: "EF-2025-08A29D" },
  ],
  quizResults: [],
  quizAttempts: [],
  messages: [
    { from: "Maya Chen", initials: "MC", color: "lilac", time: "10:42 am", unread: true, text: "The next design critique is up! I left a few notes on your latest submission.", course: "UI/UX Design Bootcamp", thread: [{ from: "Maya Chen", time: "10:42 am", text: "The next design critique is up! I left a few notes on your latest submission. You're making such thoughtful progress." }, { from: "Alex Morgan", time: "10:48 am", text: "Thank you, Maya! I'll take a look this afternoon. I've really enjoyed this week's project." }, { from: "Maya Chen", time: "10:50 am", text: "Can't wait to see what you make next. Remember, the process is just as important as the final polish ✳" }] },
    { from: "Alex Rivera", initials: "AR", color: "sunset", time: "Yesterday", unread: true, text: "Great question about promises — I added a short walkthrough to the resources.", course: "Modern JavaScript", thread: [{ from: "Alex Rivera", time: "Yesterday", text: "Great question about promises — I added a short walkthrough to the resources." }] },
    { from: "EduFlow team", initials: "EF", color: "mint", time: "Oct 22", unread: false, text: "Your October learning report is ready. You're on a 6-day streak!", course: "Your learning account", thread: [{ from: "EduFlow team", time: "Oct 22", text: "Your October learning report is ready. You're on a 6-day streak!" }] },
  ],
  reviews: {},
  reviewRecords: [
    { id: "review-1", courseId: "c02", student: "Jamie Park", rating: 5, text: "Clear examples and a lovely pace. I finally understand promises.", status: "published", date: "Oct 20, 2025" },
    { id: "review-2", courseId: "c05", student: "Taylor Reed", rating: 4, text: "Useful projects and practical explanations.", status: "published", date: "Oct 16, 2025" },
  ],
  notifications: [
    { id: "notice-1", text: "Your October learning report is ready.", read: false, date: "Oct 22" },
    { id: "notice-2", text: "Maya Chen shared feedback on your latest submission.", read: false, date: "Oct 24" },
  ],
};

let state = loadState();
let courses = [];
let quizTimer = null;
let quizSeconds = 60;

function loadState() {
  try {
    const saved = localStorage.getItem(STORAGE_KEY);
    return saved ? { ...structuredClone(initialState), ...JSON.parse(saved) } : structuredClone(initialState);
  } catch (error) {
    console.error("Could not load saved demo data:", error);
    return structuredClone(initialState);
  }
}

function saveState() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  } catch (error) {
    console.error("Could not save demo data:", error);
    showToast("Your browser couldn't save this change. Check local storage settings.", "error");
  }
}

function escapeHtml(value = "") {
  return String(value).replace(/[&<>"']/g, (char) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  })[char]);
}

function money(value) {
  return new Intl.NumberFormat("en-US", { style: "currency", currency: "USD" }).format(value);
}

function getCourse(id) {
  return courses.find((course) => course.id === id);
}

function isEnrolled(id) {
  return state.enrollments.some((enrollment) => enrollment.courseId === id);
}

function progressFor(id) {
  return state.enrollments.find((enrollment) => enrollment.courseId === id);
}

function ensureCourseCurriculum(course) {
  if (!Array.isArray(course.sections)) {
    course.sections = [{
      id: `section-${course.id}-1`,
      title: "Getting started",
      lessons: Array.from({ length: Math.max(0, Number(course.lessons) || 0) }, (_, index) => ({
        id: `lesson-${course.id}-${index + 1}`,
        title: index === 0 ? "Welcome & course overview" : `Lesson ${index + 1}: ${course.title.split(":")[0]}`,
        type: index % 4 === 1 ? "text" : index % 4 === 2 ? "pdf" : index % 4 === 3 ? "link" : "video",
        minutes: index % 4 === 0 ? 12 : 18,
        preview: index === 0,
      })),
    }];
  }
  course.sections.forEach((section) => {
    if (!Array.isArray(section.lessons)) section.lessons = [];
  });
  return course.sections;
}

function allLessons(course) {
  return ensureCourseCurriculum(course).flatMap((section) => section.lessons);
}

function pushNotification(text) {
  state.notifications.unshift({ id: `notice-${Date.now()}`, text, date: "Just now", read: false });
  state.notifications = state.notifications.slice(0, 30);
}

function visibleCourses() {
  const search = state.search.trim().toLowerCase();
  return courses.filter((course) => {
    const matchesCategory = state.category === "All" || course.category === state.category;
    const haystack = `${course.title} ${course.instructor} ${course.category}`.toLowerCase();
    return course.status === "published" && matchesCategory && (!search || haystack.includes(search));
  });
}

function courseCard(course, enrolled = false) {
  const progress = progressFor(course.id);
  return `<article class="course-card">
    <button class="course-cover cover-${escapeHtml(course.accent)}" data-action="course-detail" data-id="${escapeHtml(course.id)}" aria-label="View ${escapeHtml(course.title)}">
      <span class="cover-label">${escapeHtml(course.category)}</span><span class="cover-symbol">${escapeHtml(course.icon)}</span>
      <span class="cover-caption">${escapeHtml(course.title)}</span>
      <span class="cover-decoration"></span>
    </button>
    <div class="course-card-body">
      <button class="course-title-button" data-action="course-detail" data-id="${escapeHtml(course.id)}">${escapeHtml(course.title)}</button>
      <div class="course-instructor">${escapeHtml(course.instructor)} <span>·</span> ${escapeHtml(course.level)}</div>
      <div class="course-meta"><span class="rating">★ <strong>${Number(course.rating).toFixed(1)}</strong></span><span class="review-count">(${Number(course.reviews).toLocaleString()})</span><span class="meta-spacer"></span><span>${escapeHtml(course.duration)}</span></div>
      ${enrolled ? `<div class="mini-progress"><span><i style="width:${progress?.progress ?? 0}%"></i></span><strong>${progress?.progress ?? 0}%</strong></div>` : `<div class="course-bottom"><strong>${Number(course.price) === 0 ? "Free" : money(course.price)}</strong><span>${Number(course.students).toLocaleString()} students</span></div>`}
    </div>
  </article>`;
}

function heading(eyebrow, title, copy, action = "") {
  return `<div class="page-heading"><div><div class="eyebrow">${eyebrow}</div><h1>${title}</h1><p>${copy}</p></div>${action}</div>`;
}

function render() {
  document.querySelectorAll(".nav-item").forEach((item) => item.classList.toggle("active", item.dataset.page === state.page));
  document.getElementById("current-page-label").textContent = pageTitles[state.page] || "Discover";
  document.getElementById("learning-count").textContent = state.enrollments.length;
  document.getElementById("role-select").value = state.role;
  document.getElementById("global-search").value = state.search;
  const roleNames = { student: "Student account", instructor: "Instructor account", admin: "Admin account" };
  document.querySelector("#profile-button .profile-copy small").textContent = roleNames[state.role] || "Demo account";
  const unreadNotices = state.notifications.filter((notice) => !notice.read).length;
  document.querySelector(".notification-dot").hidden = unreadNotices === 0;
  document.getElementById("notifications-button").setAttribute("aria-label", `Notifications${unreadNotices ? ` (${unreadNotices} unread)` : ""}`);
  const page = document.getElementById("page-content");
  const renderers = {
    discover: renderDiscover,
    learning: renderLearning,
    quizzes: renderQuizzes,
    assignments: renderAssignments,
    certificates: renderCertificates,
    instructor: renderInstructor,
    admin: renderAdmin,
    messages: renderMessages,
  };
  page.innerHTML = (renderers[state.page] || renderDiscover)();
  document.getElementById("sidebar").classList.remove("sidebar-open");
}

function renderDiscover() {
  const categories = ["All", "Development", "Design", "Business", "Photography", "Lifestyle"];
  const picks = courses.filter((course) => course.status === "published").slice(0, 3);
  return `<section class="hero">
      <div class="hero-copy"><span class="hero-kicker"><span class="sparkle">✦</span> YOUR NEXT CHAPTER STARTS HERE</span>
        <h1>Make room for<br />a <em>new idea.</em></h1>
        <p>Good things happen when you stay curious. Find a class that feels like you.</p>
        <button class="button button-light" data-action="scroll-catalog">Find your next class <span>↗</span></button>
        <div class="hero-social"><div class="avatar-stack"><span>J</span><span>M</span><span>A</span><span>+</span></div><span><strong>12,000+</strong> curious minds learning today</span></div>
      </div>
      <div class="hero-art" aria-hidden="true"><div class="hero-sun"></div><div class="hero-orbit"></div><div class="hero-note note-one">keep<br />going <span>↗</span></div><div class="hero-note note-two"><span class="note-stars">★★★★★</span><br />a little progress<br />is still progress</div><div class="hero-book book-back"></div><div class="hero-book book-front"><span>IDEAS<br />IN<br />MOTION</span><i>✳</i></div><div class="hero-plant">✧</div></div>
      <div class="hero-pagination"><span class="pagination-active"></span><span></span><span></span><small>01 / 03</small></div>
    </section>
    <section class="quick-stats"><div class="quick-stat"><span class="stat-icon stat-violet">✳</span><div><strong>Learn at your pace</strong><small>Lifetime access to every class</small></div></div><div class="quick-stat"><span class="stat-icon stat-peach">♧</span><div><strong>Made by practitioners</strong><small>Learn from people who do</small></div></div><div class="quick-stat"><span class="stat-icon stat-green">↗</span><div><strong>Make progress that sticks</strong><small>Small steps, real-world skills</small></div></div></section>
    <section class="section-block" id="catalog">
      <div class="section-heading"><div><div class="eyebrow">A GOOD PLACE TO BEGIN</div><h2>Find your next favorite class</h2><p>Thoughtful classes for wherever you're headed.</p></div><button class="text-button" data-action="clear-filters">See all classes <span>→</span></button></div>
      <div class="category-row">${categories.map((category) => `<button class="category-chip ${state.category === category ? "selected" : ""}" data-action="category" data-category="${category}">${category === "All" ? "✦" : categoryIcon(category)} <span>${category}</span></button>`).join("")}</div>
      <div class="course-grid">${visibleCourses().map((course) => courseCard(course)).join("") || `<div class="empty-state"><span>⌕</span><h3>No classes found just yet</h3><p>Try a different search or explore another category.</p><button class="text-button" data-action="clear-filters">Clear filters →</button></div>`}</div>
    </section>
    <section class="instructor-cta"><div class="cta-orb">✳</div><div><span class="eyebrow">SHARE WHAT YOU KNOW</span><h2>Your experience could be<br />someone's turning point.</h2><p>Teach a class on EduFlow. We'll help you reach people who are ready to learn from you.</p><button class="button button-dark" data-page="instructor">Explore teaching <span>↗</span></button></div><div class="cta-art" aria-hidden="true"><span>TEACH<br />WHAT<br />YOU LOVE</span><i>✦</i></div></section>
    <section class="section-block popular-section"><div class="section-heading"><div><div class="eyebrow">A LITTLE INSPIRATION</div><h2>Popular this week</h2><p>Classes the community can't stop talking about.</p></div></div><div class="course-grid">${picks.map((course) => courseCard(course)).join("")}</div></section>`;
}

function categoryIcon(category) {
  return ({ Development: "⌘", Design: "✳", Business: "↗", Photography: "◉", Lifestyle: "✎" })[category] || "✦";
}

function renderLearning() {
  const enrolled = state.enrollments.map((item) => ({ ...item, course: getCourse(item.courseId) })).filter((item) => item.course);
  const completed = enrolled.filter((item) => item.progress >= 100).length;
  return `${heading("YOUR LEARNING", "Keep that momentum.", "A little progress every day adds up to something wonderful.", `<button class="button button-outline" data-page="discover">Explore classes <span>↗</span></button>`)}
    <div class="learning-banner"><div class="learning-banner-text"><span class="eyebrow">YOUR LEARNING SNAPSHOT</span><h2>You're showing up. <span>That's what counts.</span></h2><p>You have ${enrolled.length} ${enrolled.length === 1 ? "class" : "classes"} in progress and ${completed} completed. Keep your streak alive.</p></div><div class="snapshot-stats"><div><strong>${enrolled.length}</strong><span>IN PROGRESS</span></div><div><strong>${completed}</strong><span>COMPLETED</span></div><div><strong>6 <small>days</small></strong><span>YOUR STREAK</span></div></div><span class="learning-banner-star">✳</span></div>
    <div class="section-heading section-heading-tight"><div><div class="eyebrow">PICK UP WHERE YOU LEFT OFF</div><h2>Your classes</h2></div><div class="segmented"><button class="selected">All classes</button><button data-action="filter-completed">Completed</button></div></div>
    ${enrolled.length ? `<div class="learning-list">${enrolled.map(({ course, progress, lastLesson }) => `<article class="learning-card"><div class="learning-cover cover-${escapeHtml(course.accent)}"><span>${escapeHtml(course.icon)}</span><i>${escapeHtml(course.category)}</i></div><div class="learning-card-content"><div class="learning-card-kicker">${escapeHtml(course.category)} <span>·</span> ${escapeHtml(course.duration)}</div><h3>${escapeHtml(course.title)}</h3><p>with ${escapeHtml(course.instructor)}</p><div class="progress-label"><span>YOUR PROGRESS <strong>${progress}%</strong></span><span>${Math.round(course.lessons * progress / 100)} of ${course.lessons} lessons</span></div><div class="progress-track"><span style="width:${progress}%"></span></div><div class="last-lesson"><span>↳</span> Next up: ${escapeHtml(lastLesson || "Introduction")}</div></div><button class="button button-dark learning-continue" data-action="continue-course" data-id="${escapeHtml(course.id)}">${progress >= 100 ? "Review class" : "Continue learning"} <span>→</span></button></article>`).join("")}</div>` : `<div class="empty-state"><span>▤</span><h3>Your next chapter is waiting</h3><p>Find a class that sparks your curiosity and start learning today.</p><button class="button button-dark" data-page="discover">Explore classes <span>↗</span></button></div>`}
    <div class="payment-strip"><div><span class="eyebrow">YOUR ACCOUNT</span><strong>Everything in one place</strong></div><span>${state.payments.length} course purchases</span><button class="text-button" data-action="show-payments">View payment history →</button></div>`;
}

function renderQuizzes() {
  const results = state.quizResults;
  return `${heading("PRACTICE & PROGRESS", "A quick check-in.", "Try a short quiz to see how much has clicked. No pressure, just practice.")}
    <div class="quiz-feature"><div><span class="eyebrow">READY WHEN YOU ARE</span><h2>Little quizzes.<br /><em>Big aha moments.</em></h2><p>Pick up a few new ideas, get instant feedback, and see what to explore next.</p><div class="quiz-feature-meta"><span>◷ 1 minute</span><span>✦ 3 questions</span><span>↗ Instant results</span></div><button class="button button-light" data-action="start-quiz">Try the JavaScript quiz <span>→</span></button></div><div class="quiz-illustration"><div class="quiz-paper"><span>✳</span><strong>Quick<br />check-in</strong><i>✓</i></div><div class="quiz-scribble">you've got<br />this! ✦</div></div></div>
    <div class="section-heading section-heading-tight"><div><div class="eyebrow">YOUR PRACTICE</div><h2>Recent quiz results</h2></div><span class="muted">${results.length} ${results.length === 1 ? "attempt" : "attempts"}</span></div>
    ${results.length ? `<div class="simple-table-wrap"><table class="simple-table"><thead><tr><th>QUIZ</th><th>COURSE</th><th>DATE</th><th>SCORE</th><th>RESULT</th></tr></thead><tbody>${results.map((result) => `<tr><td><strong>${escapeHtml(result.title)}</strong></td><td>${escapeHtml(result.course)}</td><td>${escapeHtml(result.date)}</td><td><strong>${result.score}%</strong></td><td><span class="status-pill ${result.score >= 70 ? "status-green" : "status-amber"}">${result.score >= 70 ? "Passed" : "Keep practicing"}</span></td></tr>`).join("")}</tbody></table></div>` : `<div class="empty-state compact-empty"><span>◷</span><h3>Your first result is a minute away</h3><p>Quizzes are a friendly way to see what you've learned.</p><button class="text-button" data-action="start-quiz">Start your first quiz →</button></div>`}`;
}

function renderAssignments() {
  return `${heading("SHOW WHAT YOU KNOW", "Your assignments.", "A place for your ideas, your practice, and your progress.")}<div class="assignment-callout"><span class="callout-icon">✳</span><div><strong>Learning happens when you make things.</strong><p>Submit your work here and your instructor will get back to you with thoughtful feedback.</p></div><span class="assignment-count">${state.submissions.length} total</span></div>
    <div class="assignment-list">${state.submissions.map((item, index) => {
      const course = getCourse(item.courseId);
      return `<article class="assignment-card"><div class="assignment-symbol ${course ? `symbol-${escapeHtml(course.accent)}` : ""}">▧</div><div class="assignment-info"><span class="assignment-course">${escapeHtml(course?.title || "Your class")}</span><h3>${escapeHtml(item.title)}</h3><p>${item.submitted ? `Submitted ${escapeHtml(item.submitted)}` : `Due ${escapeHtml(item.due)}`}</p></div><span class="status-pill ${item.status === "Graded" ? "status-green" : item.status === "In review" ? "status-blue" : "status-amber"}">${escapeHtml(item.status)}</span><button class="button ${item.status === "Not started" ? "button-dark" : "button-outline"}" data-action="submit-assignment" data-index="${index}">${item.status === "Not started" ? "Submit work" : item.status === "Graded" ? "View feedback" : "View submission"} <span>→</span></button></article>`;
    }).join("")}</div><div class="assignment-note"><span>✦</span> Your instructor will be notified as soon as you submit.</div>`;
}

function renderCertificates() {
  return `${heading("MILESTONES WORTH CELEBRATING", "Look how far you've come.", "Every completed class is a little proof of what you're capable of.")}<div class="certificate-summary"><span class="certificate-summary-icon">♧</span><div><strong>${state.certificates.length} ${state.certificates.length === 1 ? "certificate earned" : "certificates earned"}</strong><span>Each certificate has a unique ID anyone can verify.</span></div><button class="text-button" data-action="verify-certificate">Verify a certificate →</button></div>
    ${state.certificates.length ? `<div class="certificate-grid">${state.certificates.map((item) => { const course = getCourse(item.courseId); return `<article class="certificate-card"><div class="certificate-art"><div class="certificate-seal">✳<small>EDUFLOW</small></div><span class="certificate-overline">CERTIFICATE OF COMPLETION</span><h3>${escapeHtml(course?.title || "Course completion")}</h3><span class="certificate-recipient">Proudly presented to</span><strong class="recipient-name">Alex Morgan</strong><span class="certificate-by">with ${escapeHtml(course?.instructor || "EduFlow")}</span><div class="certificate-art-footer"><span>${escapeHtml(item.issued)}</span><span>VERIFIED · ${escapeHtml(item.verificationId)}</span></div></div><div class="certificate-actions"><span>Earned ${escapeHtml(item.issued)}</span><button class="text-button" data-action="download-certificate" data-id="${escapeHtml(item.courseId)}">Download certificate ↓</button><button class="icon-button" data-action="verify-id" data-id="${escapeHtml(item.verificationId)}" aria-label="Verify certificate">↗</button></div></article>`; }).join("")}</div>` : `<div class="empty-state"><span>♧</span><h3>Your next milestone is out there</h3><p>Finish a class to earn a certificate you can share with the world.</p><button class="button button-dark" data-page="learning">Back to learning <span>↗</span></button></div>`}`;
}

function renderInstructor() {
  const mine = courses.filter((course) => course.instructor === "Alex Morgan");
  const pending = mine.filter((course) => course.status === "pending").length;
  return `${heading("INSTRUCTOR STUDIO", "Teach what you love.", "Create a class, share what you've learned, and grow a community.", `<button class="button button-dark" data-action="create-course">＋ Create a class</button>`)}
    <div class="instructor-welcome"><div class="welcome-copy"><span class="eyebrow">YOUR CREATOR JOURNEY</span><h2>Your experience can<br />open someone's next door.</h2><p>Every great class starts with something you love sharing. Build yours one lesson at a time.</p><button class="button button-light" data-action="create-course">Start creating <span>↗</span></button></div><div class="welcome-shapes"><div>✳</div><span>YOUR<br />IDEAS<br />BELONG<br />HERE</span></div></div>
    <div class="metric-grid"><div class="metric-card"><span class="metric-icon metric-lilac">↗</span><span>ALL-TIME EARNINGS</span><strong>$2,840.50</strong><small>↑ 12.8% this month</small></div><div class="metric-card"><span class="metric-icon metric-peach">♧</span><span>TOTAL STUDENTS</span><strong>148</strong><small>Across your classes</small></div><div class="metric-card"><span class="metric-icon metric-mint">★</span><span>AVERAGE RATING</span><strong>4.9 <small>/ 5</small></strong><small>From 32 thoughtful reviews</small></div><div class="metric-card"><span class="metric-icon metric-blue">▤</span><span>YOUR CLASSES</span><strong>${mine.length}</strong><small>${pending} awaiting approval</small></div></div>
    <div class="section-heading section-heading-tight"><div><div class="eyebrow">YOUR TEACHING SPACE</div><h2>Classes & curriculum</h2></div><button class="text-button" data-action="create-course">Create a new class →</button></div>
    ${mine.length ? `<div class="simple-table-wrap"><table class="simple-table"><thead><tr><th>CLASS</th><th>STUDENTS</th><th>EARNINGS</th><th>STATUS</th><th></th></tr></thead><tbody>${mine.map((course) => `<tr><td><div class="table-course"><span class="table-course-mark cover-${escapeHtml(course.accent)}">${escapeHtml(course.icon)}</span><div><strong>${escapeHtml(course.title)}</strong><small>${escapeHtml(course.category)} · ${course.lessons} lessons</small></div></div></td><td>${Number(course.students || 0).toLocaleString()}</td><td>${money(course.earnings || 0)}</td><td><span class="status-pill ${course.status === "published" ? "status-green" : "status-amber"}">${course.status === "published" ? "Published" : "In review"}</span></td><td><button class="text-button" data-action="curriculum" data-id="${escapeHtml(course.id)}">Manage →</button></td></tr>`).join("")}</tbody></table></div>` : `<div class="empty-state compact-empty"><span>↗</span><h3>Your first class starts with an idea</h3><p>Draft a title and we'll help you shape the rest.</p><button class="button button-dark" data-action="create-course">Create your first class <span>→</span></button></div>`}
    <div class="payout-row"><div><span class="eyebrow">YOUR NEXT PAYOUT</span><strong>${money(state.payments.filter((payment) => payment.status === "Paid").reduce((total, payment) => total + payment.amount * 0.85, 0))} <span>· demo earnings</span></strong></div><button class="button button-outline" data-action="show-payments">See earnings report <span>→</span></button></div>
    <div class="section-heading section-heading-tight"><div><div class="eyebrow">STUDENT WORK</div><h2>Assignments to review</h2></div></div>
    ${state.submissions.filter((item) => item.status === "In review").map((item) => `<article class="assignment-card"><div class="assignment-symbol">▧</div><div class="assignment-info"><span class="assignment-course">${escapeHtml(getCourse(item.courseId)?.title || "Your class")}</span><h3>${escapeHtml(item.title)}</h3><p>${escapeHtml(item.submitted || "Submitted")}</p></div><span class="status-pill status-blue">In review</span><button class="button button-dark" data-action="grade-assignment" data-index="${state.submissions.indexOf(item)}">Review work →</button></article>`).join("") || `<p class="muted">No submissions are awaiting review.</p>`}`;
}

function renderAdmin() {
  const pending = courses.filter((course) => course.status === "pending");
  const revenue = state.payments.filter((payment) => payment.status === "Paid").reduce((sum, payment) => sum + payment.amount, 0);
  const activeUsers = state.users.filter((user) => user.status === "active").length;
  return `${heading("EDUFLOW OVERVIEW", "A learning space that works.", "Manage your marketplace, support your community, and keep things growing.", `<button class="button button-outline" data-action="export-csv">↓ Export report</button>`)}
    <div class="metric-grid admin-metrics"><div class="metric-card"><span class="metric-icon metric-lilac">▤</span><span>TOTAL COURSES</span><strong>${courses.length}</strong><small>Across all categories</small></div><div class="metric-card"><span class="metric-icon metric-peach">♧</span><span>ACTIVE DEMO USERS</span><strong>${activeUsers}</strong><small>${state.users.length - activeUsers} suspended</small></div><div class="metric-card"><span class="metric-icon metric-mint">↗</span><span>DEMO REVENUE</span><strong>${money(revenue)}</strong><small>No real payment is processed</small></div><div class="metric-card"><span class="metric-icon metric-yellow">◷</span><span>NEEDS YOUR ATTENTION</span><strong>${pending.length + state.refunds.filter((refund) => refund.status === "requested").length}</strong><small>${pending.length} course approvals</small></div></div>
    <div class="section-heading section-heading-tight"><div><div class="eyebrow">A QUICK REVIEW</div><h2>Classes waiting for approval</h2></div><span class="muted">${pending.length} pending</span></div>
    ${pending.length ? `<div class="approval-list">${pending.map((course) => `<article class="approval-card"><div class="table-course"><span class="table-course-mark cover-${escapeHtml(course.accent)}">${escapeHtml(course.icon)}</span><div><strong>${escapeHtml(course.title)}</strong><small>${escapeHtml(course.category)} · Submitted by ${escapeHtml(course.instructor)}</small></div></div><span class="status-pill status-amber">Needs review</span><div class="approval-actions"><button class="button button-outline" data-action="course-detail" data-id="${escapeHtml(course.id)}">Preview</button><button class="button button-dark" data-action="approve-course" data-id="${escapeHtml(course.id)}">Approve ✓</button></div></article>`).join("")}</div>` : `<div class="empty-state compact-empty"><span>✳</span><h3>You're all caught up</h3><p>New classes submitted for review will show up here.</p></div>`}
    <div class="admin-lower"><div class="admin-panel"><div class="panel-heading"><div><span class="eyebrow">RECENT ACTIVITY</span><h3>Payments & refunds</h3></div><button class="text-button" data-action="show-payments">View all →</button></div><div class="recent-payments">${state.payments.slice(0, 4).map((payment) => { const course = getCourse(payment.courseId); return `<div class="payment-row"><span class="payment-avatar cover-${escapeHtml(course?.accent || "lilac")}">${escapeHtml(course?.icon || "✳")}</span><span><strong>${escapeHtml(course?.title || "Course purchase")}</strong><small>${escapeHtml(payment.id)} · ${escapeHtml(payment.date)} · ${escapeHtml(payment.status)}</small></span><b>${money(payment.amount)}</b></div>`; }).join("") || "<p>No demo payments recorded.</p>"}</div>${state.refunds.filter((refund) => refund.status === "requested").map((refund) => `<div class="payment-row"><span>↩</span><span><strong>Refund request · ${escapeHtml(getCourse(refund.courseId)?.title || "Course")}</strong><small>${escapeHtml(refund.reason)}</small></span><button class="text-button" data-action="approve-refund" data-id="${escapeHtml(refund.id)}">Approve refund</button></div>`).join("")}</div><div class="admin-panel admin-tools"><div class="panel-heading"><div><span class="eyebrow">YOUR TOOLKIT</span><h3>Helpful shortcuts</h3></div><span>✳</span></div><button data-action="export-csv"><span>↧</span><div><strong>Download a CSV report</strong><small>Courses, enrollments, payments, refunds</small></div><i>→</i></button><button data-action="review-management"><span>★</span><div><strong>Manage reviews</strong><small>${state.reviewRecords.length} demo reviews · show or hide</small></div><i>→</i></button><button data-action="user-management"><span>♙</span><div><strong>Manage demo users</strong><small>${state.users.length} profiles and account status</small></div><i>→</i></button><button data-action="show-payments"><span>＄</span><div><strong>Review payment records</strong><small>${state.payments.length} recent transactions</small></div><i>→</i></button><button data-action="reset-demo"><span>⟲</span><div><strong>Reset demo data</strong><small>Restore the original sample</small></div><i>→</i></button></div></div>`;
}

function renderMessages() {
  const active = state.messages[state.activeConversation] || state.messages[0];
  if (!active) return `${heading("YOUR LEARNING COMMUNITY", "Good conversations start here.", "Send a message when you're ready.")}`;
  const isInstructor = active.from !== "EduFlow team" && active.from !== "Alex Morgan";
  const initials = escapeHtml(active.initials);
  return `${heading("YOUR LEARNING COMMUNITY", "Good conversations start here.", "Ask a question, share a win, or say hello to your instructor.")}
    <div class="messages-panel"><div class="message-sidebar"><div class="message-search"><span>⌕</span><input id="message-search" placeholder="Find a conversation" /></div><div class="message-section-label">YOUR CONVERSATIONS <span>${state.messages.filter((message) => message.unread).length}</span></div>${state.messages.map((message, index) => `<button class="conversation ${index === state.activeConversation ? "conversation-active" : ""}" data-action="open-conversation" data-index="${index}"><span class="avatar avatar-${escapeHtml(message.color)}">${escapeHtml(message.initials)}</span><span class="conversation-copy"><strong>${escapeHtml(message.from)}</strong><small>${escapeHtml(message.text)}</small></span><span class="conversation-time">${escapeHtml(message.time)}${message.unread ? "<i></i>" : ""}</span></button>`).join("")}</div>
    <div class="message-thread"><div class="thread-header"><span class="avatar avatar-${escapeHtml(active.color)}">${initials}</span><div><strong>${escapeHtml(active.from)}</strong><span>${isInstructor ? `Instructor · ${escapeHtml(active.course)}` : escapeHtml(active.course)}</span></div><button class="icon-button" aria-label="Conversation options">···</button></div><div class="thread-date">YOUR CONVERSATION</div>${(active.thread || [{ from: active.from, time: active.time, text: active.text }]).map((message) => `<div class="message-bubble ${message.from === "Alex Morgan" ? "sent" : "received"}"><p>${escapeHtml(message.text)}</p><span>${escapeHtml(message.time)}${message.from === "Alex Morgan" ? " · ✓✓" : ""}</span></div>`).join("")}<form class="message-compose" id="message-form"><input name="message" placeholder="Write a thoughtful reply..." required maxlength="500" /><button class="button button-dark" type="submit" aria-label="Send message">Send <span>↗</span></button></form></div></div>`;
}

function detailModal(course) {
  const sections = ensureCourseCurriculum(course);
  const lessonCount = sections.reduce((total, section) => total + section.lessons.length, 0);
  const publishedReviews = state.reviewRecords.filter((review) => review.courseId === course.id && review.status === "published");
  return `<div class="modal-backdrop" data-action="close-modal"><section class="modal course-modal" role="dialog" aria-modal="true" aria-labelledby="modal-title"><button class="modal-close" data-action="close-modal" aria-label="Close">×</button>
    <div class="modal-cover cover-${escapeHtml(course.accent)}"><span>${escapeHtml(course.category)}</span><strong>${escapeHtml(course.icon)}</strong></div>
    <div class="modal-content"><div class="eyebrow">${escapeHtml(course.category)} · ${escapeHtml(course.level)} · ${escapeHtml(course.language || "English")}</div><h2 id="modal-title">${escapeHtml(course.title)}</h2>
    <div class="modal-instructor"><span class="avatar avatar-user">${escapeHtml(course.instructor.split(" ").map((part) => part[0]).join("").slice(0, 2))}</span><div><strong>${escapeHtml(course.instructor)}</strong><small>${escapeHtml(course.role || "Instructor")}</small></div></div>
    <p class="modal-description">${escapeHtml(course.description)}</p><div class="detail-stats"><span>★ <strong>${Number(course.rating).toFixed(1)}</strong> (${Number(course.reviews).toLocaleString()} reviews)</span><span>◷ ${escapeHtml(course.duration)}</span><span>▤ ${lessonCount} lessons</span></div>
    <div class="modal-curriculum"><strong>Course curriculum</strong>${sections.length ? sections.map((section, sectionIndex) => `<span>${String(sectionIndex + 1).padStart(2, "0")} &nbsp; ${escapeHtml(section.title)}${section.lessons.map((lesson) => `<small>${escapeHtml(lesson.title)} · ${escapeHtml(lesson.type)} · ${Number(lesson.minutes) || 0} min${lesson.preview ? " · preview" : ""}</small>`).join("")}</span>`).join("") : "<span>Curriculum is being prepared.</span>"}</div>
    ${publishedReviews.length ? `<div class="modal-curriculum"><strong>Student reviews</strong>${publishedReviews.slice(0, 3).map((review) => `<span>★ ${Number(review.rating)}/5 · ${escapeHtml(review.student)}<small>${escapeHtml(review.text)}</small></span>`).join("")}</div>` : ""}
    ${state.reviews[course.id] ? `<div class="review-thanks">✦ Your ${state.reviews[course.id].rating}-star review is saved. Thanks for sharing!</div>` : isEnrolled(course.id) ? `<form class="review-form" id="review-form" data-id="${escapeHtml(course.id)}"><label for="review-text">Enjoying the class? Leave a review</label><div><select name="rating" aria-label="Your rating"><option value="5">★★★★★ — Loved it</option><option value="4">★★★★☆ — Really good</option><option value="3">★★★☆☆ — It's okay</option><option value="2">★★☆☆☆ — Could be better</option><option value="1">★☆☆☆☆ — Not for me</option></select><button class="text-button" type="submit">Post review →</button></div><textarea id="review-text" name="review" placeholder="What did you enjoy?" maxlength="2000" required></textarea></form>` : ""}
    <div class="modal-action-row"><strong>${Number(course.price) === 0 ? "Free" : money(course.price)}</strong>${isEnrolled(course.id) ? `<button class="button button-dark" data-action="close-modal-and-learn" data-id="${escapeHtml(course.id)}">Go to class <span>→</span></button>` : `<button class="button button-dark" data-action="enroll-course" data-id="${escapeHtml(course.id)}">${Number(course.price) === 0 ? "Join this class" : "Enroll in this class"} <span>↗</span></button>`}</div><small class="secure-note">♧ &nbsp; Demo checkout only · No real payment is processed</small></div></section></div>`;
}

function showModal(content) {
  closeModal();
  document.getElementById("modal-root").innerHTML = content;
  document.body.classList.add("modal-open");
  document.querySelector(".modal-close")?.focus();
}

function closeModal() {
  if (quizTimer) clearInterval(quizTimer);
  quizTimer = null;
  document.getElementById("modal-root").innerHTML = "";
  document.body.classList.remove("modal-open");
}

function showToast(message, type = "success") {
  const toast = document.createElement("div");
  toast.className = `toast toast-${type}`;
  toast.innerHTML = `<span>${type === "error" ? "!" : "✳"}</span><strong>${escapeHtml(message)}</strong>`;
  document.getElementById("toast-region").append(toast);
  window.setTimeout(() => toast.remove(), 3400);
}

function enrollCourse(id) {
  const course = getCourse(id);
  if (!course) return;
  if (!isEnrolled(id)) {
    state.enrollments.unshift({ courseId: id, progress: 0, lastLesson: "Introduction" });
    if (course.price > 0) {
      state.payments.unshift({ id: `pay-${Date.now().toString().slice(-6)}`, courseId: id, date: new Intl.DateTimeFormat("en-US", { month: "short", day: "2-digit", year: "numeric" }).format(new Date()), amount: Number(course.price), status: "Paid" });
      showToast(`You're enrolled! Demo payment of ${money(course.price)} recorded.`);
    } else {
      showToast("You're in! Your new class is ready.");
    }
    saveState();
  }
  closeModal();
  state.page = "learning";
  render();
}

function beginQuiz() {
  quizSeconds = 60;
  const questions = [
    { text: "Which keyword declares a variable that can be reassigned?", options: ["const", "let", "static"], correct: 1 },
    { text: "What does `Promise.all()` do?", options: ["Runs promises one at a time", "Waits for all promises to settle successfully", "Cancels pending promises"], correct: 1 },
    { text: "Which array method returns a new array of matching items?", options: ["filter()", "forEach()", "push()"], correct: 0 },
  ];
  showModal(`<div class="modal-backdrop"><section class="modal quiz-modal" role="dialog" aria-modal="true"><button class="modal-close" data-action="close-modal" aria-label="Close">×</button><div class="eyebrow">MODERN JAVASCRIPT · QUICK QUIZ</div><div class="quiz-progress-heading"><h2>Three little questions.</h2><span class="quiz-timer" id="quiz-timer">◷ 01:00</span></div><p class="modal-description">Take a breath, trust what you know. You've got one minute.</p><form id="quiz-form">${questions.map((question, index) => `<fieldset class="quiz-question"><legend><span>0${index + 1}</span> ${question.text}</legend>${question.options.map((option, optionIndex) => `<label class="quiz-option"><input type="radio" name="question-${index}" value="${optionIndex}" ${optionIndex === 0 ? "required" : ""} /><span>${option}</span></label>`).join("")}</fieldset>`).join("")}<button class="button button-dark quiz-submit" type="submit">See how you did <span>→</span></button></form></section></div>`);
  quizTimer = window.setInterval(() => {
    quizSeconds -= 1;
    const timer = document.getElementById("quiz-timer");
    if (timer) timer.textContent = `◷ 00:${String(Math.max(quizSeconds, 0)).padStart(2, "0")}`;
    if (quizSeconds <= 0) submitQuiz(questions);
  }, 1000);
  document.getElementById("quiz-form").addEventListener("submit", (event) => {
    event.preventDefault();
    submitQuiz(questions);
  });
}

function submitQuiz(questions) {
  if (!quizTimer) return;
  clearInterval(quizTimer);
  quizTimer = null;
  const form = document.getElementById("quiz-form");
  const answers = questions.map((_, index) => form?.querySelector(`input[name="question-${index}"]:checked`));
  const score = Math.round(answers.reduce((total, answer, index) => total + (Number(answer?.value) === questions[index].correct ? 1 : 0), 0) / questions.length * 100);
  const result = { title: "Modern JavaScript check-in", course: "Modern JavaScript: From Zero to Pro", date: new Intl.DateTimeFormat("en-US", { month: "short", day: "2-digit", year: "numeric" }).format(new Date()), score };
  state.quizResults.unshift(result);
  saveState();
  showModal(`<div class="modal-backdrop"><section class="modal quiz-result-modal" role="dialog" aria-modal="true"><button class="modal-close" data-action="close-modal" aria-label="Close">×</button><div class="result-sparkle">${score >= 70 ? "✳" : "↗"}</div><div class="eyebrow">YOUR QUICK CHECK-IN</div><h2>${score >= 70 ? "Look at you go." : "Every try is progress."}</h2><div class="score-ring"><strong>${score}<small>%</small></strong></div><p>You got ${answers.filter((answer, index) => Number(answer?.value) === questions[index].correct).length} out of ${questions.length} right. ${score >= 70 ? "Those ideas are really starting to click." : "A little more practice and you'll have it."}</p><button class="button button-dark" data-action="quiz-done">See my results <span>→</span></button></section></div>`);
}

function createCourseModal() {
  showModal(`<div class="modal-backdrop" data-action="close-modal"><section class="modal form-modal" role="dialog" aria-modal="true"><button class="modal-close" data-action="close-modal" aria-label="Close">×</button><div class="eyebrow">A NEW CLASS BEGINS</div><h2>What would you love to teach?</h2><p class="modal-description">Start with the basics. You can shape the curriculum as you go.</p><form id="course-form"><label>Class title<input name="title" required maxlength="80" placeholder="e.g. Finding your creative confidence" /></label><div class="form-row"><label>Category<select name="category"><option>Design</option><option>Development</option><option>Business</option><option>Photography</option><option>Lifestyle</option></select></label><label>Price (USD)<input name="price" type="number" min="0" max="499" step="0.01" value="0" required /></label></div><label>What will students learn?<textarea name="description" rows="3" maxlength="400" placeholder="A short, welcoming description..." required></textarea></label><div class="form-note">Your class will be saved as a draft and submitted for admin review.</div><button class="button button-dark form-submit" type="submit">Create class draft <span>→</span></button></form></section></div>`);
}

function exportCsv() {
  const rows = [["Record", "ID", "Course", "Date", "Amount", "Status"]];
  state.payments.forEach((payment) => rows.push(["Payment", payment.id, getCourse(payment.courseId)?.title || "Course", payment.date, payment.amount, payment.status]));
  state.enrollments.forEach((enrollment) => rows.push(["Enrollment", enrollment.courseId, getCourse(enrollment.courseId)?.title || "Course", "", "", `${enrollment.progress}% complete`]));
  const csv = rows.map((row) => row.map((value) => `"${String(value).replace(/"/g, '""')}"`).join(",")).join("\r\n");
  const link = document.createElement("a");
  link.href = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
  link.download = "eduflow-report.csv";
  link.click();
  URL.revokeObjectURL(link.href);
  showToast("Your CSV report is ready to go.");
}

function handleAction(action, target, clickEvent = null) {
  const id = target.dataset.id;
  if (action === "course-detail") {
    const course = getCourse(id);
    if (course) showModal(detailModal(course));
  } else if (action === "enroll-course") {
    enrollCourse(id);
  } else if (action === "close-modal") {
    if (target.classList.contains("modal-backdrop") && target !== clickEvent?.target) return;
    closeModal();
  } else if (action === "close-modal-and-learn") {
    closeModal();
    state.page = "learning";
    render();
  } else if (action === "category") {
    state.category = target.dataset.category;
    state.page = "discover";
    render();
  } else if (action === "clear-filters") {
    state.category = "All"; state.search = ""; render();
  } else if (action === "scroll-catalog") {
    document.getElementById("catalog")?.scrollIntoView({ behavior: "smooth" });
  } else if (action === "continue-course") {
    const enrollment = progressFor(id);
    const course = getCourse(id);
    if (enrollment && course) {
      enrollment.progress = Math.min(enrollment.progress + 8, 100);
      enrollment.lastLesson = enrollment.progress === 100 ? "Course complete!" : `Lesson ${Math.ceil(course.lessons * enrollment.progress / 100)} · ${course.title.split(":")[0]}`;
      if (enrollment.progress === 100 && !state.certificates.some((certificate) => certificate.courseId === id)) {
        state.certificates.unshift({ courseId: id, issued: new Intl.DateTimeFormat("en-US", { month: "short", day: "2-digit", year: "numeric" }).format(new Date()), verificationId: `EF-2025-${Math.random().toString(36).slice(2, 8).toUpperCase()}` });
        showToast("Class complete! Your certificate is ready to celebrate.");
      } else {
        showToast("Nice work. Your progress has been saved.");
      }
      saveState(); render();
    }
  } else if (action === "start-quiz") {
    beginQuiz();
  } else if (action === "quiz-done") {
    closeModal(); state.page = "quizzes"; render();
  } else if (action === "submit-assignment") {
    const item = state.submissions[Number(target.dataset.index)];
    if (!item) return;
    if (item.status === "Not started") {
      showModal(`<div class="modal-backdrop"><section class="modal form-modal" role="dialog" aria-modal="true"><button class="modal-close" data-action="close-modal" aria-label="Close">×</button><div class="eyebrow">MAKE IT YOURS</div><h2>Submit your work.</h2><p class="modal-description">${escapeHtml(item.title)} · Due ${escapeHtml(item.due)}</p><form id="assignment-form" data-index="${Number(target.dataset.index)}"><label>Your work<textarea name="work" rows="6" required maxlength="2000" placeholder="Tell your instructor what you made, or paste a link to your project..."></textarea></label><label>Attach a link (optional)<input name="link" type="url" placeholder="https://" /></label><button class="button button-dark form-submit" type="submit">Send to instructor <span>↗</span></button></form></section></div>`);
    } else {
      showToast(item.status === "Graded" ? "Instructor feedback: thoughtful work — keep experimenting!" : `Your work was submitted ${item.submitted}.`, "success");
    }
  } else if (action === "verify-certificate") {
    showModal(`<div class="modal-backdrop"><section class="modal form-modal" role="dialog" aria-modal="true"><button class="modal-close" data-action="close-modal" aria-label="Close">×</button><div class="eyebrow">A LITTLE PROOF GOES A LONG WAY</div><h2>Verify a certificate.</h2><p class="modal-description">Enter the verification ID shown on an EduFlow certificate.</p><form id="verify-form"><label>Verification ID<input name="verificationId" required placeholder="EF-2025-08A29D" /></label><button class="button button-dark form-submit" type="submit">Check certificate <span>↗</span></button></form><div id="verification-result"></div></section></div>`);
  } else if (action === "verify-id") {
    showToast(`Verified · ${id} is a valid EduFlow certificate.`);
  } else if (action === "download-certificate") {
    const course = getCourse(id);
    const certificate = state.certificates.find((item) => item.courseId === id);
    if (course && certificate) {
      const printable = window.open("", "_blank", "noopener");
      if (printable) {
        printable.document.write(`<title>EduFlow certificate</title><style>body{font-family:Georgia,serif;text-align:center;padding:12vh 10vw;color:#30284c;border:12px double #c2ace8;margin:24px}h1{font-size:38px}p{font-size:20px;margin-top:3em}small{display:block;margin-top:5em}</style><p>EDUFLOW · CERTIFICATE OF COMPLETION</p><h1>${escapeHtml(course.title)}</h1><p>Proudly presented to <strong>Alex Morgan</strong></p><p>with ${escapeHtml(course.instructor)}</p><small>Verified · ${escapeHtml(certificate.verificationId)} · ${escapeHtml(certificate.issued)}</small>`);
        printable.document.close();
        printable.print();
      } else showToast("Allow pop-ups to print your certificate.", "error");
    }
  } else if (action === "create-course") {
    createCourseModal();
  } else if (action === "approve-course") {
    const course = getCourse(id);
    if (course?.status === "pending") {
      course.status = "published";
      saveState(); render();
      showToast("Class approved and published in the marketplace.");
    }
  } else if (action === "curriculum") {
    const course = getCourse(id);
    if (course) showModal(`<div class="modal-backdrop"><section class="modal form-modal" role="dialog" aria-modal="true"><button class="modal-close" data-action="close-modal" aria-label="Close">×</button><div class="eyebrow">CURRICULUM BUILDER</div><h2>${escapeHtml(course.title)}</h2><p class="modal-description">Your course has ${course.lessons} lessons across 4 sections. Add a lesson to keep building your curriculum.</p><div class="curriculum-preview"><span>01 &nbsp; Welcome & course overview <small>Video · 8 min</small></span><span>02 &nbsp; The foundations <small>Video · 18 min</small></span><span>03 &nbsp; Make something real <small>Project · Assignment</small></span><span>＋ &nbsp; Add a lesson <small>Video · PDF · Text · Link</small></span></div><button class="button button-dark form-submit" data-action="curriculum-add" data-id="${escapeHtml(id)}">＋ Add a lesson</button></section></div>`);
  } else if (action === "curriculum-add") {
    const course = getCourse(id);
    if (course) {
      course.lessons += 1;
      saveState();
      showToast("Lesson added to your course curriculum.");
      closeModal(); render();
    }
  } else if (action === "export-csv") {
    exportCsv();
  } else if (action === "show-payments") {
    showModal(`<div class="modal-backdrop"><section class="modal form-modal payments-modal" role="dialog" aria-modal="true"><button class="modal-close" data-action="close-modal" aria-label="Close">×</button><div class="eyebrow">YOUR EDUFLOW ACCOUNT</div><h2>Payment records.</h2><p class="modal-description">Demo transactions from your course enrollments. No real payment was processed.</p><div class="payment-history">${state.payments.map((payment) => `<div class="payment-history-row"><div><strong>${escapeHtml(getCourse(payment.courseId)?.title || "Course purchase")}</strong><small>${escapeHtml(payment.id)} · ${escapeHtml(payment.date)}</small></div><span>${money(payment.amount)}</span><span class="status-pill status-green">${escapeHtml(payment.status)}</span></div>`).join("") || "<p>No payments yet.</p>"}</div><button class="button button-outline form-submit" data-action="refund-demo">Request a demo refund</button></section></div>`);
  } else if (action === "refund-demo") {
    closeModal();
    showToast("Refund request received. An admin will review it.");
  } else if (action === "reset-demo") {
    showModal(`<div class="modal-backdrop"><section class="modal form-modal" role="dialog" aria-modal="true"><button class="modal-close" data-action="close-modal" aria-label="Close">×</button><div class="eyebrow">START FRESH</div><h2>Reset your demo workspace?</h2><p class="modal-description">This restores the original courses, progress, and example records in this browser.</p><button class="button button-dark form-submit" data-action="confirm-reset">Reset demo data</button></section></div>`);
  } else if (action === "confirm-reset") {
    localStorage.removeItem(STORAGE_KEY);
    state = structuredClone(initialState);
    closeModal(); render(); showToast("Demo data restored.");
  } else if (action === "notifications") {
    state.notifications = 0;
    saveState();
    showModal(`<div class="modal-backdrop"><section class="modal form-modal"><button class="modal-close" data-action="close-modal" aria-label="Close">×</button><div class="eyebrow">A NOTE FROM YOUR COMMUNITY</div><h2>You're right on track.</h2><p class="modal-description">Your learning streak is at 6 days. Maya Chen left feedback on your design submission, and your new course recommendations are ready.</p><button class="button button-dark form-submit" data-action="close-modal">Sounds good <span>→</span></button></section></div>`);
  } else if (action === "open-conversation") {
    const message = state.messages[Number(target.dataset.index)];
    if (message) {
      message.unread = false;
      state.activeConversation = Number(target.dataset.index);
      saveState(); render();
    }
  } else if (action === "filter-completed") {
    showToast("Completed classes appear here when you finish a course.");
  }
}

document.addEventListener("click", (event) => {
  const pageButton = event.target.closest("[data-page]");
  if (pageButton) {
    event.preventDefault();
    state.page = pageButton.dataset.page;
    state.search = "";
    render();
    return;
  }
  const actionButton = event.target.closest("[data-action]");
  if (actionButton) handleAction(actionButton.dataset.action, actionButton, event);
});

document.getElementById("global-search").addEventListener("input", (event) => {
  state.search = event.target.value;
  if (state.page !== "discover") state.page = "discover";
  render();
  const search = document.getElementById("global-search");
  search.focus();
  search.setSelectionRange(search.value.length, search.value.length);
});

document.getElementById("role-select").addEventListener("change", (event) => {
  state.role = event.target.value;
  state.page = event.target.value === "student" ? "discover" : event.target.value;
  saveState(); render();
});

document.getElementById("notifications-button").addEventListener("click", (event) => handleAction("notifications", event.currentTarget, event));
document.getElementById("mobile-menu").addEventListener("click", () => document.getElementById("sidebar").classList.toggle("sidebar-open"));
document.getElementById("profile-button").addEventListener("click", () => showToast("You're signed in as Alex Morgan (demo account)."));

document.addEventListener("submit", (event) => {
  const form = event.target;
  if (form.id === "course-form") {
    event.preventDefault();
    const formData = new FormData(form);
    const title = String(formData.get("title")).trim();
    if (!title) return;
    const course = {
      id: `c-${Date.now()}`, title, category: String(formData.get("category")),
      instructor: "Alex Morgan", role: "EduFlow Instructor", rating: 0, reviews: 0,
      students: 0, price: Number(formData.get("price")), duration: "0h 00m", lessons: 0,
      level: "All levels", accent: ["lilac", "mint", "rose", "blue", "yellow"][courses.length % 5],
      icon: "✳", status: "pending", description: String(formData.get("description")).trim(),
      earnings: 0,
    };
    state.customCourses.unshift(course);
    courses.unshift(course);
    saveState(); closeModal(); state.page = "instructor"; render();
    showToast("Class draft created and sent for admin review.");
  } else if (form.id === "assignment-form") {
    event.preventDefault();
    const item = state.submissions[Number(form.dataset.index)];
    if (!item) return;
      const formData = new FormData(form);
      item.work = String(formData.get("work")).trim();
      item.link = String(formData.get("link") || "").trim();
      item.status = "In review";
    item.submitted = new Intl.DateTimeFormat("en-US", { month: "short", day: "2-digit", year: "numeric" }).format(new Date());
    saveState(); closeModal(); render();
    showToast("Your assignment is with your instructor. Nice work!");
  } else if (form.id === "review-form") {
    event.preventDefault();
    const formData = new FormData(form);
    state.reviews[form.dataset.id] = { rating: Number(formData.get("rating")), text: String(formData.get("review") || "").trim() };
    saveState();
    const course = getCourse(form.dataset.id);
    if (course) showModal(detailModal(course));
    showToast("Thanks for leaving a thoughtful review.");
  } else if (form.id === "verify-form") {
    event.preventDefault();
    const id = String(new FormData(form).get("verificationId")).trim().toUpperCase();
    const certificate = state.certificates.find((item) => item.verificationId.toUpperCase() === id);
    const result = document.getElementById("verification-result");
    result.innerHTML = certificate ? `<div class="verify-result verify-valid"><strong>✓ Certificate verified</strong><span>${escapeHtml(getCourse(certificate.courseId)?.title || "Course completion")} · Alex Morgan · ${escapeHtml(certificate.issued)}</span><small>Verification ID: ${escapeHtml(certificate.verificationId)}</small></div>` : `<div class="verify-result verify-invalid"><strong>We couldn't find that ID.</strong><span>Check the ID and try again.</span></div>`;
  } else if (form.id === "message-form") {
    event.preventDefault();
    const input = form.elements.message;
    if (!input.value.trim()) return;
    const active = state.messages[state.activeConversation];
    if (!active) return;
    const text = input.value.trim();
    const message = { from: "Alex Morgan", time: "Just now", text };
    active.thread ||= [];
    active.thread.push(message);
    active.text = text;
    active.time = "Just now";
    saveState();
    render();
    showToast("Your message has been sent.");
  }
});

document.addEventListener("keydown", (event) => {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") {
    event.preventDefault();
    document.getElementById("global-search").focus();
  }
  if (event.key === "Escape") closeModal();
});

async function initialize() {
  try {
    const response = await fetch("/api/courses", { headers: { Accept: "application/json" } });
    if (!response.ok) throw new Error(`Course catalog request failed (${response.status}).`);
    const catalog = await response.json();
    if (!Array.isArray(catalog)) throw new Error("Course catalog data has an unexpected format.");
    courses = [...catalog.map((course) => ({ ...course })), ...(state.customCourses || [])];
    saveState();
    render();
  } catch (error) {
    console.error("Could not load the course catalog:", error);
    document.getElementById("page-content").innerHTML = `<div class="load-error"><span>!</span><h1>We couldn't open the course catalog.</h1><p>${escapeHtml(error.message)} Start the Java server from the project folder and refresh this page.</p></div>`;
  }
}

initialize();
