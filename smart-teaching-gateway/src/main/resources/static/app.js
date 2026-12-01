// ==================== Constants & State ====================
var BASE = 'http://localhost:8088/api';
var token = '';

// ==================== Toast ====================
function toast(msg, type) {
  type = type || 'info';
  var el = document.getElementById('toast');
  el.textContent = msg;
  el.className = 'toast ' + type;
  el.style.display = 'block';
  setTimeout(function() { el.style.display = 'none'; }, 3000);
}

// ==================== Show Result Box ====================
function showResult(id, data) {
  var el = document.getElementById(id);
  el.style.display = 'block';
  el.innerHTML = '<pre>' + JSON.stringify(data, null, 2) + '</pre>';
}

// ==================== Show Homework JSON ====================
function showHomeworkJson(id, data, title) {
  var el = document.getElementById(id);
  el.style.display = 'block';
  var content = (typeof data === 'string') ? data : JSON.stringify(data, null, 2);
  var html = '';
  if (title) {
    html += '<div class="hw-section-title">' + escapeHtml(title) + '</div>';
  }
  html += '<div style="white-space: pre-wrap; font-family: Consolas, Courier New, monospace; font-size: 13px; line-height: 1.6; color: #333; padding: 14px 16px; background: #fafafa; border-radius: 8px;">' + escapeHtml(content) + '</div>';
  el.innerHTML = html;
}

// ==================== Render Homework Questions ====================
function renderHomeworkQuestions(id, data) {
  var el = document.getElementById(id);
  el.style.display = 'block';
  el.style.fontFamily = "'Segoe UI','Microsoft YaHei',sans-serif";
  el.style.whiteSpace = 'normal';
  el.style.background = 'transparent';
  el.style.padding = '0';
  el.style.maxHeight = 'none';
  el.style.fontSize = '14px';
  if (!data || data.error) {
    el.innerHTML = '<div class="hw-section-title">错误</div><div style="padding:14px 16px;color:#ff4d4f;">' + escapeHtml(JSON.stringify(data)) + '</div>';
    return;
  }
  var html = '';
  html += '<div class="hw-section-title">📋 作业详情</div>';
  html += '<div class="hw-info-bar">';
  html += '<div class="hw-info-item"><span class="hw-label">标题</span><span class="hw-value">' + escapeHtml(data.title || '-') + '</span></div>';
  html += '<div class="hw-info-item"><span class="hw-label">学科</span><span class="hw-value">' + escapeHtml(data.subject || '-') + '</span></div>';
  html += '<div class="hw-info-item"><span class="hw-label">总分</span><span class="hw-value">' + (data.totalScore != null ? data.totalScore : '-') + ' 分</span></div>';
  var statusLower = (data.status || '').toLowerCase();
  var statusLabel = statusLower === 'published' ? '已发布' : statusLower === 'draft' ? '草稿' : statusLower === 'closed' ? '已关闭' : (data.status || '-');
  html += '<div class="hw-info-item"><span class="hw-label">状态</span><span class="hw-value"><span class="hw-status-tag hw-status-' + statusLower + '">' + escapeHtml(statusLabel) + '</span></span></div>';
  html += '<div class="hw-info-item"><span class="hw-label">布置教师</span><span class="hw-value">' + escapeHtml(data.teacherName || '-') + '</span></div>';
  if (data.deadline) html += '<div class="hw-info-item"><span class="hw-label">截止时间</span><span class="hw-value">' + escapeHtml(formatDateTime(data.deadline)) + '</span></div>';
  if (data.createTime) html += '<div class="hw-info-item"><span class="hw-label">创建时间</span><span class="hw-value">' + escapeHtml(formatDateTime(data.createTime)) + '</span></div>';
  if (data.description) html += '<div class="hw-info-item hw-info-full"><span class="hw-label">描述</span><span class="hw-value">' + escapeHtml(data.description) + '</span></div>';
  html += '</div>';
  var records = data.answerRecords || [];
  if (records.length === 0) {
    html += '<div style="padding:16px;color:#999;text-align:center;background:#fafafa;border-radius:0 0 8px 8px;">暂无题目数据</div>';
  } else {
    html += '<div class="hw-section-title" style="border-radius:0;">📝 题目列表（共 ' + records.length + ' 题）</div>';
    for (var i = 0; i < records.length; i++) {
      html += buildQuestionCard(records[i], i);
    }
  }
  el.innerHTML = html;
}

function buildQuestionCard(r, index) {
  var typeLabel = getTypeLabel(r.questionType);
  var typeClass = getTypeClass(r.questionType);
  var html = '<div class="hw-question-card">';
  html += '<div class="hw-q-header">';
  html += '<span class="hw-q-num">第' + (index + 1) + '题</span>';
  html += '<span class="hw-q-type ' + typeClass + '">' + typeLabel + '</span>';
  html += '<span class="hw-q-score">' + (r.maxScore != null ? r.maxScore : '-') + ' 分</span>';
  if (r.isAiMarked) html += '<span class="hw-q-badge hw-q-ai">AI 已批改</span>';
  if (r.isManualMarked) html += '<span class="hw-q-badge hw-q-manual">已复核</span>';
  html += '</div><div class="hw-q-body">';
  html += '<div class="hw-q-row"><span class="hw-q-label">题目</span><span class="hw-q-content">' + escapeHtml(r.questionContent || '-') + '</span></div>';
  if (r.referenceAnswer)
    html += '<div class="hw-q-row"><span class="hw-q-label">参考答案</span><span class="hw-q-content hw-q-ref">' + escapeHtml(r.referenceAnswer) + '</span></div>';
  if (r.studentAnswer != null && r.studentAnswer !== '')
    html += '<div class="hw-q-row"><span class="hw-q-label">学生答案</span><span class="hw-q-content hw-q-stu">' + escapeHtml(r.studentAnswer) + '</span></div>';
  if (r.studentId != null && r.studentId !== 0)
    html += '<div class="hw-q-row"><span class="hw-q-label">学生ID</span><span class="hw-q-content">' + escapeHtml(String(r.studentId)) + '</span></div>';
  if (r.isAiMarked || r.finalScore != null) {
    html += '<div class="hw-q-score-row">';
    if (r.aiScore != null) {
      var pct = r.maxScore > 0 ? Math.round(r.aiScore / r.maxScore * 100) : 0;
      var c = pct >= 80 ? '#52c41a' : pct >= 50 ? '#faad14' : '#ff4d4f';
      html += '<div class="hw-q-score-tag"><span class="hw-q-label">AI 评分</span><span class="hw-q-score-val" style="color:' + c + '">' + r.aiScore + ' / ' + r.maxScore + '</span></div>';
    }
    if (r.finalScore != null)
      html += '<div class="hw-q-score-tag"><span class="hw-q-label">最终得分</span><span class="hw-q-score-val hw-q-final">' + r.finalScore + ' / ' + r.maxScore + '</span></div>';
    html += '</div>';
  }
  if (r.aiComment)
    html += '<div class="hw-q-row"><span class="hw-q-label">AI 评语</span><span class="hw-q-content hw-q-comment">' + escapeHtml(r.aiComment) + '</span></div>';
  if (r.manualComment)
    html += '<div class="hw-q-row"><span class="hw-q-label">教师评语</span><span class="hw-q-content" style="background:#fff7e6;border-left:3px solid #fa8c16;padding:10px 14px;border-radius:6px">' + escapeHtml(r.manualComment) + '</span></div>';
  if (r.errorAnalysis)
    html += '<div class="hw-q-row"><span class="hw-q-label">错误分析</span><span class="hw-q-content hw-q-error">' + escapeHtml(r.errorAnalysis) + '</span></div>';
  html += '</div></div>';
  return html;
}

// ==================== Render Answer Records ====================
function renderAnswerRecords(id, data) {
  var el = document.getElementById(id);
  el.style.display = 'block';
  el.style.fontFamily = "'Segoe UI','Microsoft YaHei',sans-serif";
  el.style.whiteSpace = 'normal';
  el.style.background = 'transparent';
  el.style.padding = '0';
  el.style.maxHeight = 'none';
  el.style.fontSize = '14px';
  if (!data || data.error) {
    el.innerHTML = '<div class="hw-section-title">错误</div><div style="padding:14px 16px;color:#ff4d4f;">' + escapeHtml(JSON.stringify(data)) + '</div>';
    return;
  }
  var records = Array.isArray(data) ? data : [data];
  var html = '<div class="hw-section-title">📝 提交结果（共 ' + records.length + ' 题）</div>';
  for (var i = 0; i < records.length; i++) {
    html += buildAnswerCard(records[i], i);
  }
  el.innerHTML = html;
}

function buildAnswerCard(r, index) {
  var typeLabel = getTypeLabel(r.questionType);
  var typeClass = getTypeClass(r.questionType);
  var html = '<div class="hw-question-card">';
  html += '<div class="hw-q-header">';
  html += '<span class="hw-q-num">第' + (index + 1) + '题</span>';
  html += '<span class="hw-q-type ' + typeClass + '">' + typeLabel + '</span>';
  html += '<span class="hw-q-score">' + (r.maxScore != null ? r.maxScore : '-') + ' 分</span>';
  if (r.isAiMarked) html += '<span class="hw-q-badge hw-q-ai">AI 已批改</span>';
  if (r.isManualMarked) html += '<span class="hw-q-badge hw-q-manual">已复核</span>';
  html += '</div><div class="hw-q-body">';
  html += '<div class="hw-q-row"><span class="hw-q-label">题目</span><span class="hw-q-content">' + escapeHtml(r.questionContent || '-') + '</span></div>';
  html += '<div class="hw-q-row"><span class="hw-q-label">学生答案</span><span class="hw-q-content hw-q-stu">' + escapeHtml(r.studentAnswer || '（未作答）') + '</span></div>';
  if (r.referenceAnswer)
    html += '<div class="hw-q-row"><span class="hw-q-label">参考答案</span><span class="hw-q-content hw-q-ref">' + escapeHtml(r.referenceAnswer) + '</span></div>';
  html += '<div class="hw-q-score-row">';
  if (r.aiScore != null) {
    var pct = r.maxScore > 0 ? Math.round(r.aiScore / r.maxScore * 100) : 0;
    var c = pct >= 80 ? '#52c41a' : pct >= 50 ? '#faad14' : '#ff4d4f';
    html += '<div class="hw-q-score-tag"><span class="hw-q-label">AI 评分</span><span class="hw-q-score-val" style="color:' + c + '">' + r.aiScore + ' / ' + r.maxScore + '</span></div>';
  }
  if (r.finalScore != null)
    html += '<div class="hw-q-score-tag"><span class="hw-q-label">最终得分</span><span class="hw-q-score-val hw-q-final">' + r.finalScore + ' / ' + r.maxScore + '</span></div>';
  html += '</div>';
  if (r.aiComment)
    html += '<div class="hw-q-row"><span class="hw-q-label">AI 评语</span><span class="hw-q-content hw-q-comment">' + escapeHtml(r.aiComment) + '</span></div>';
  if (r.manualComment)
    html += '<div class="hw-q-row"><span class="hw-q-label">教师评语</span><span class="hw-q-content" style="background:#fff7e6;border-left:3px solid #fa8c16;padding:10px 14px;border-radius:6px">' + escapeHtml(r.manualComment) + '</span></div>';
  if (r.errorAnalysis)
    html += '<div class="hw-q-row"><span class="hw-q-label">错误分析</span><span class="hw-q-content hw-q-error">' + escapeHtml(r.errorAnalysis) + '</span></div>';
  html += '</div></div>';
  return html;
}

// ==================== Format DateTime ====================
function formatDateTime(str) {
  if (!str) return '-';
  if (Array.isArray(str)) {
    var pad = function(n) { return n < 10 ? '0' + n : n; };
    return str[0] + '-' + pad(str[1]) + '-' + pad(str[2]) + ' ' + pad(str[3]) + ':' + pad(str[4]);
  }
  return str;
}

// ==================== Escape HTML ====================
function escapeHtml(text) {
  if (!text) return '';
  return String(text)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

// ==================== Type Label Mapping ====================
function getTypeLabel(type) {
  var map = {
    SYLLABUS: '教学大纲',
    LESSON_PLAN: '详细教案',
    QUESTIONS: '课堂提问',
    COURSEWARE_OUTLINE: '课件大纲',
    HOMEWORK: '课后作业'
  };
  return map[type] || (type || '');
}

// ==================== Render Single Content Section ====================
function renderSection(label, content) {
  return '<div class="lp-section">' +
    '<div class="lp-section-title">' + escapeHtml(label) + '</div>' +
    '<div class="content-text" style="white-space: pre-wrap;">' + escapeHtml(content) + '</div>' +
    '</div>';
}

// ==================== Show Lesson Prep Result (multi-field) ====================
var LP_FIELDS = {
  syllabus: '教学大纲',
  lessonPlanContent: '详细教案',
  classroomQuestions: '课堂提问',
  coursewareOutline: '课件大纲',
  homeworkExercises: '课后作业'
};

function showLessonPrepResult(id, data) {
  var el = document.getElementById(id);
  el.style.display = 'block';
  if (!data) { el.innerHTML = '<pre>null</pre>'; return; }

  var html = '';

  // 场景1：单类型 LessonPrepResponse { content, generateType }
  if (data.content && data.generateType) {
    html += renderSection(getTypeLabel(data.generateType), data.content);
  } else {
    // 场景2：多字段（LessonPlanResponse 或 generateAll 的 Map）
    var hasAny = false;
    for (var key in LP_FIELDS) {
      var value = data[key];
      // 若 value 是 { content: "..." } 对象，解包
      if (value && typeof value === 'object' && !Array.isArray(value) && value.content) {
        value = value.content;
      }
      if (value && typeof value === 'string' && value.trim()) {
        html += renderSection(LP_FIELDS[key], value);
        hasAny = true;
      }
    }
    if (!hasAny) {
      // 没有匹配到备课字段，回退 JSON 展示
      html = '<pre>' + JSON.stringify(data, null, 2) + '</pre>';
    }
  }

  el.innerHTML = html;
}

// ==================== API Call ====================
async function api(method, url, body, auth) {
  if (auth === undefined) auth = true;
  var headers = { 'Content-Type': 'application/json' };
  if (auth && token) headers['Authorization'] = 'Bearer ' + token;
  var opts = { method: method, headers: headers };
  if (body) opts.body = JSON.stringify(body);
  var res = await fetch(BASE + url, opts);
  var text = await res.text();
  if (!text) {
    var svc = url.split('/')[1] || 'unknown';
    throw new Error('[Service: ' + svc + '] No response. Is the backend service running and registered with Nacos?');
  }
  var data;
  try {
    data = JSON.parse(text);
  } catch (e) {
    throw new Error('Service returned non-JSON (HTTP ' + res.status + '). Check if backend is running.');
  }
  if (!res.ok && data.code !== 200) throw new Error(data.message || ('Request failed: HTTP ' + res.status));
  return data;
}

// ==================== Auth ====================
function showLogin() {
  document.getElementById('teacherRegisterForm').style.display = 'none';
  document.getElementById('studentRegisterForm').style.display = 'none';
  document.getElementById('loginForm').style.display = 'block';
}
function showTeacherRegister() {
  document.getElementById('loginForm').style.display = 'none';
  document.getElementById('studentRegisterForm').style.display = 'none';
  document.getElementById('teacherRegisterForm').style.display = 'block';
}
function showStudentRegister() {
  document.getElementById('loginForm').style.display = 'none';
  document.getElementById('teacherRegisterForm').style.display = 'none';
  document.getElementById('studentRegisterForm').style.display = 'block';
}

async function login() {
  var username = document.getElementById('loginUsername').value.trim();
  var password = document.getElementById('loginPassword').value;
  if (!username || !password) return toast('Please enter username and password', 'error');
  try {
    var res = await api('POST', '/auth/login', { username: username, password: password }, false);
    if (res.code === 200 && res.data) {
      token = res.data.token;
      sessionStorage.setItem('token', token);
      sessionStorage.setItem('user', JSON.stringify(res.data));
      document.getElementById('displayName').textContent = res.data.name || res.data.username;
      document.getElementById('loginPage').style.display = 'none';
      document.getElementById('appPage').style.display = 'block';
      applyRoleSidebar();
      applyUserDefaults(res.data);
      toast('Login successful!', 'success');
    } else {
      toast(res.message || 'Login failed', 'error');
    }
  } catch (e) {
    toast(e.message || 'Network error', 'error');
  }
}

async function teacherRegister() {
  var body = {
    username: document.getElementById('tRegUsername').value.trim(),
    password: document.getElementById('tRegPassword').value,
    phone: document.getElementById('tRegPhone').value.trim(),
    school: document.getElementById('tRegSchool').value.trim(),
    subject: document.getElementById('tRegSubject').value.trim()
  };
  if (!body.username || !body.password || !body.phone || !body.school || !body.subject) {
    return toast('请填写所有必填字段', 'error');
  }
  try {
    var res = await api('POST', '/auth/register', body, false);
    if (res.code === 200) {
      token = res.data.token;
      sessionStorage.setItem('token', token);
      sessionStorage.setItem('user', JSON.stringify(res.data));
      document.getElementById('displayName').textContent = res.data.name || res.data.username;
      document.getElementById('loginPage').style.display = 'none';
      document.getElementById('appPage').style.display = 'block';
      applyRoleSidebar();
      applyUserDefaults(res.data);
      toast('教师注册成功!', 'success');
    } else {
      toast(res.message || '注册失败', 'error');
    }
  } catch (e) {
    toast(e.message || '网络错误', 'error');
  }
}

async function studentRegister() {
  var body = {
    username: document.getElementById('sRegUsername').value.trim(),
    password: document.getElementById('sRegPassword').value,
    name: document.getElementById('sRegName').value.trim(),
    school: document.getElementById('sRegSchool').value.trim(),
    grade: document.getElementById('sRegGrade').value.trim(),
    className: document.getElementById('sRegClass').value.trim()
  };
  if (!body.username || !body.password || !body.school || !body.grade || !body.className) {
    return toast('请填写所有必填字段', 'error');
  }
  try {
    var res = await api('POST', '/auth/student/register', body, false);
    if (res.code === 200) {
      token = res.data.token;
      sessionStorage.setItem('token', token);
      sessionStorage.setItem('user', JSON.stringify(res.data));
      document.getElementById('displayName').textContent = res.data.name || res.data.username;
      document.getElementById('loginPage').style.display = 'none';
      document.getElementById('appPage').style.display = 'block';
      applyRoleSidebar();
      applyUserDefaults(res.data);
      toast('学生注册成功!', 'success');
    } else {
      toast(res.message || '注册失败', 'error');
    }
  } catch (e) {
    toast(e.message || '网络错误', 'error');
  }
}

// ==================== 用户下拉菜单 ====================
function toggleDropdown(e) {
  e.stopPropagation();
  var menu = document.getElementById('dropdownMenu');
  menu.classList.toggle('open');
}

function closeDropdown() {
  var menu = document.getElementById('dropdownMenu');
  menu.classList.remove('open');
}

// 点击页面其他地方关闭下拉
document.addEventListener('click', function(e) {
  var dropdown = document.getElementById('userDropdown');
  if (dropdown && !dropdown.contains(e.target)) {
    closeDropdown();
  }
});

function logout() {
  closeDropdown();
  token = '';
  sessionStorage.clear();
  document.getElementById('appPage').style.display = 'none';
  document.getElementById('loginPage').style.display = 'flex';
}

// ==================== Role-based Sidebar ====================
function applyRoleSidebar() {
  var user = JSON.parse(sessionStorage.getItem('user') || '{}');
  var isTeacher = user.role === 'TEACHER';
  document.querySelectorAll('.sidebar a[data-page="lesson-prep"]').forEach(function(a) {
    a.style.display = isTeacher ? '' : 'none';
  });
  document.querySelectorAll('.sidebar a[data-page="homework"]').forEach(function(a) {
    a.style.display = isTeacher ? '' : 'none';
  });
  document.querySelectorAll('.sidebar a[data-page="student-work"]').forEach(function(a) {
    a.style.display = isTeacher ? '' : 'none';
  });
  document.querySelectorAll('.sidebar a[data-page="marking"]').forEach(function(a) {
    a.style.display = isTeacher ? '' : 'none';
  });
  document.querySelectorAll('.sidebar a[data-page="student-homework"]').forEach(function(a) {
    a.style.display = isTeacher ? 'none' : '';
  });
  // 学生默认激活"我的作业"页
  if (!isTeacher) {
    document.querySelectorAll('.sidebar a').forEach(function(a) { a.classList.remove('active'); });
    var studentLink = document.querySelector('.sidebar a[data-page="student-homework"]');
    if (studentLink) studentLink.classList.add('active');
    document.querySelectorAll('.page').forEach(function(p) { p.classList.remove('active'); });
    var studentPage = document.getElementById('page-student-homework');
    if (studentPage) studentPage.classList.add('active');
    // 自动加载作业列表
    setTimeout(function() { studentListHomework(); }, 300);
  }
  // 根据角色更新首页欢迎语
  var introEl = document.getElementById('dashboardIntro');
  if (introEl) {
    introEl.innerHTML = isTeacher
      ? 'AI 备课——一键生成教学大纲、教案、课堂提问、课件大纲、课后作业<br>作业管理——布置作业、学生答题、自动批改、AI 主观题批改'
      : '欢迎同学！在这里你可以查看和提交老师布置的作业，查看批改结果和AI反馈，与老师互动交流。';
  }
}

// ==================== Apply User Defaults ====================
function applyUserDefaults(user) {
  // 教师：学科默认填入备课/作业页面的学科字段
  if (user.subject) {
    var lpSubjectEl = document.getElementById('lpSubject');
    if (lpSubjectEl) lpSubjectEl.value = user.subject;
    var hwSubjectEl = document.getElementById('hwSubject');
    if (hwSubjectEl) hwSubjectEl.value = user.subject;
  }
}

// ==================== Init - Check Saved Token ====================
(function () {
  var saved = sessionStorage.getItem('token');
  if (saved) {
    token = saved;
    var user = JSON.parse(sessionStorage.getItem('user') || '{}');
    document.getElementById('displayName').textContent = user.name || user.username || 'User';
    document.getElementById('loginPage').style.display = 'none';
    document.getElementById('appPage').style.display = 'block';
    applyRoleSidebar();
    applyUserDefaults(user);
  }
})();

// ==================== Profile ====================
var profileCurrentData = null;
var profileIsEditMode = false;

function openProfilePage() {
  // 切换到个人资料页面
  document.querySelectorAll('.sidebar a').forEach(function(x) { x.classList.remove('active'); });
  document.querySelectorAll('.page').forEach(function(p) { p.classList.remove('active'); });
  var page = document.getElementById('page-profile');
  if (page) {
    page.classList.add('active');
    loadProfilePage();
  }
}

async function loadProfilePage() {
  var user = JSON.parse(sessionStorage.getItem('user') || '{}');
  if (!user.userId) {
    document.getElementById('profileLoading').textContent = '登录已过期，请重新登录';
    return;
  }

  document.getElementById('profileView').innerHTML = '<div id="profileLoading" style="text-align:center;padding:24px;color:#999">加载中…</div>';
  profileIsEditMode = false;

  try {
    var res = await api('GET', '/auth/profile?userId=' + user.userId + '&role=' + (user.role || ''));
    if (res.code === 200 && res.data) {
      profileCurrentData = res.data;
      renderProfileView(res.data);
    } else {
      document.getElementById('profileView').innerHTML = '<div style="color:#ff4d4f;padding:12px">加载失败: ' + (res.message || '未知错误') + '</div>';
    }
  } catch (e) {
    // fallback：使用本地数据
    profileCurrentData = user;
    renderProfileView(user);
  }
}

function renderProfileView(profile) {
  var container = document.getElementById('profileView');
  var roleLabel = profile.role === 'TEACHER' ? '教师' : '学生';
  var avatarText = (profile.name || profile.username || '?').charAt(0).toUpperCase();
  var hasAvatar = profile.avatar && profile.avatar.trim();
  var displayName = profile.name || profile.username || '-';
  var iconColors = {'学校':'#ff9a76','电话':'#67b26f','学科':'#f093fb','班级':'#4facfe','用户ID':'#43e97b','用户名':'#fa709a'};

  function icon(cls, bg, txt) { return '<div class="profile-info-card-icon" style="background:' + bg + '">' + cls + '</div>'; }

  var html = '';

  // 英雄区 - 渐变背景大卡片
  html += '<div class="profile-hero">';
  html += '<div class="profile-hero-avatar">';
  if (hasAvatar) {
    html += '<img src="' + escapeHtml(profile.avatar.trim()) + '" alt="头像" onerror="this.style.display=\'none\';this.parentElement.textContent=\'' + avatarText + '\'">';
  } else {
    html += avatarText;
  }
  html += '</div>';
  html += '<div class="profile-hero-name">' + escapeHtml(displayName) + '</div>';
  html += '<div class="profile-hero-sub">@' + escapeHtml(profile.username || '-') + '</div>';
  html += '<div class="profile-hero-badges">';
  html += '<span class="profile-hero-badge">🎓 ' + roleLabel + '</span>';
  if (profile.school) html += '<span class="profile-hero-badge">🏫 ' + escapeHtml(profile.school) + '</span>';
  html += '</div>';
  html += '</div>';

  // 信息卡片网格（查看模式）
  html += '<div id="profileViewMode">';
  html += '<div class="profile-info-section">';
  html += '<div class="profile-info-card">' + icon('🏫', iconColors['学校']) + '<div class="profile-info-card-body"><div class="profile-info-card-label">学校</div><div class="profile-info-card-value">' + escapeHtml(profile.school || '未设置') + '</div></div></div>';
  html += '<div class="profile-info-card">' + icon('🆔', iconColors['用户ID']) + '<div class="profile-info-card-body"><div class="profile-info-card-label">用户ID</div><div class="profile-info-card-value">' + (profile.id || profile.userId || '-') + '</div></div></div>';
  html += '<div class="profile-info-card">' + icon('👤', iconColors['用户名']) + '<div class="profile-info-card-body"><div class="profile-info-card-label">用户名</div><div class="profile-info-card-value">' + escapeHtml(profile.username || '-') + '</div></div></div>';

  if (profile.role === 'TEACHER') {
    html += '<div class="profile-info-card">' + icon('📞', iconColors['电话']) + '<div class="profile-info-card-body"><div class="profile-info-card-label">电话</div><div class="profile-info-card-value">' + escapeHtml(profile.phone || '未设置') + '</div></div></div>';
    html += '<div class="profile-info-card">' + icon('📐', iconColors['学科']) + '<div class="profile-info-card-body"><div class="profile-info-card-label">任教学科</div><div class="profile-info-card-value">' + escapeHtml(profile.subject || '未设置') + '</div></div></div>';
  }
  if (profile.role === 'STUDENT') {
    html += '<div class="profile-info-card">' + icon('📋', iconColors['班级']) + '<div class="profile-info-card-body"><div class="profile-info-card-label">所在班级</div><div class="profile-info-card-value">' + escapeHtml(profile.className || '未设置') + '</div></div></div>';
  }
  html += '</div>';
  html += '<div class="profile-view-actions"><button class="btn btn-primary" onclick="switchToEditMode()">✏️ 编辑资料</button></div>';
  html += '</div>';

  // 编辑表单（隐藏）
  html += '<div id="profileEditMode" class="profile-edit-section">';
  html += '<div class="profile-edit-grid">';
  html += '<div class="profile-field"><label>头像URL</label><input id="pfAvatar" value="' + escapeHtml(profile.avatar || '') + '" placeholder="请输入头像图片链接"></div>';
  html += '<div class="profile-field"><label>学校</label><input id="pfSchool" value="' + escapeHtml(profile.school || '') + '" placeholder="请输入学校名称"></div>';
  if (profile.role === 'TEACHER') {
    html += '<div class="profile-field"><label>电话</label><input id="pfPhone" value="' + escapeHtml(profile.phone || '') + '" placeholder="请输入手机号"></div>';
    html += '<div class="profile-field"><label>学科</label><input id="pfSubject" value="' + escapeHtml(profile.subject || '') + '" placeholder="请输入任教学科"></div>';
  }
  if (profile.role === 'STUDENT') {
    html += '<div class="profile-field"><label>班级</label><input id="pfClassName" value="' + escapeHtml(profile.className || '') + '" placeholder="请输入所在班级"></div>';
  }
  html += '</div>';
  html += '<div class="profile-edit-actions">';
  html += '<button class="btn btn-cancel" onclick="cancelEditMode()">取消</button>';
  html += '<button class="btn btn-primary" onclick="saveProfilePage()">💾 保存修改</button>';
  html += '</div>';
  html += '</div>';

  container.innerHTML = html;
}

function switchToEditMode() {
  profileIsEditMode = true;
  document.getElementById('profileViewMode').style.display = 'none';
  document.getElementById('profileEditMode').classList.add('active');
}

function cancelEditMode() {
  profileIsEditMode = false;
  document.getElementById('profileViewMode').style.display = '';
  document.getElementById('profileEditMode').classList.remove('active');
  // 恢复表单值为当前数据
  if (profileCurrentData) {
    var avatarEl = document.getElementById('pfAvatar');
    if (avatarEl) avatarEl.value = profileCurrentData.avatar || '';
    var schoolEl = document.getElementById('pfSchool');
    if (schoolEl) schoolEl.value = profileCurrentData.school || '';
    if (profileCurrentData.role === 'TEACHER') {
      var phoneEl = document.getElementById('pfPhone');
      if (phoneEl) phoneEl.value = profileCurrentData.phone || '';
      var subjectEl = document.getElementById('pfSubject');
      if (subjectEl) subjectEl.value = profileCurrentData.subject || '';
    }
    if (profileCurrentData.role === 'STUDENT') {
      var classNameEl = document.getElementById('pfClassName');
      if (classNameEl) classNameEl.value = profileCurrentData.className || '';
    }
  }
}

async function saveProfilePage() {
  var user = JSON.parse(sessionStorage.getItem('user') || '{}');
  if (!user.userId) return toast('登录已过期，请重新登录', 'error');

  var updates = {};

  var avatarEl = document.getElementById('pfAvatar');
  if (avatarEl) updates.avatar = avatarEl.value.trim();

  var schoolEl = document.getElementById('pfSchool');
  if (schoolEl) updates.school = schoolEl.value.trim();

  if (user.role === 'TEACHER') {
    var phoneEl = document.getElementById('pfPhone');
    if (phoneEl) updates.phone = phoneEl.value.trim();
    var subjectEl = document.getElementById('pfSubject');
    if (subjectEl) updates.subject = subjectEl.value.trim();
  }

  if (user.role === 'STUDENT') {
    var classNameEl = document.getElementById('pfClassName');
    if (classNameEl) updates.className = classNameEl.value.trim();
  }

  try {
    var res = await api('PUT', '/auth/profile?userId=' + user.userId + '&role=' + (user.role || ''), updates);
    if (res.code === 200 && res.data) {
      // 更新 sessionStorage
      var updatedUser = JSON.parse(JSON.stringify(user));
      if (updates.avatar !== undefined) updatedUser.avatar = updates.avatar;
      if (updates.school !== undefined) updatedUser.school = updates.school;
      if (updates.phone !== undefined) updatedUser.phone = updates.phone;
      if (updates.subject !== undefined) updatedUser.subject = updates.subject;
      if (updates.className !== undefined) updatedUser.className = updates.className;
      sessionStorage.setItem('user', JSON.stringify(updatedUser));

      // 更新本地缓存
      profileCurrentData = res.data;

      // 刷新顶部显示名称
      document.getElementById('displayName').textContent = updatedUser.name || updatedUser.username || 'User';

      // 回到查看模式
      renderProfileView(res.data);
      profileIsEditMode = false;

      toast('个人资料更新成功！', 'success');
    } else {
      toast(res.message || '保存失败', 'error');
    }
  } catch (e) {
    toast(e.message, 'error');
  }
}

// ==================== Sidebar Navigation ====================
document.querySelectorAll('.sidebar a').forEach(function (a) {
  a.addEventListener('click', function (e) {
    e.preventDefault();
    document.querySelectorAll('.sidebar a').forEach(function (x) { x.classList.remove('active'); });
    this.classList.add('active');
    document.querySelectorAll('.page').forEach(function (p) { p.classList.remove('active'); });
    var target = document.getElementById('page-' + this.dataset.page);
    if (target) {
      target.classList.add('active');
      if (this.dataset.page === 'homework') { initQuestionBuilder(); teacherListMyHomework(); }
      if (this.dataset.page === 'student-work') teacherAutoLoadSubmissions();
      if (this.dataset.page === 'student-homework') studentListHomework();
    }
  });
});

// ==================== Lesson Prep ====================
async function generateLessonPrep() {
  var user = JSON.parse(sessionStorage.getItem('user') || '{}');
  var teacherId = user.userId;
  if (!teacherId) return toast('Login expired, please login again', 'error');
  var body = {
    subject: document.getElementById('lpSubject').value,
    grade: document.getElementById('lpGrade').value,
    topic: document.getElementById('lpTitle').value,
    teacherId: teacherId,
    generateType: document.getElementById('lpType').value
  };
  try {
    toast('Generating, AI processing...', 'info');
    var res = await api('POST', '/teacher/lesson-prep/generate', body);
    if (res.code === 200) {
      showLessonPrepResult('lpResult', res.data);
      toast('Lesson prep generated!', 'success');
    } else {
      showLessonPrepResult('lpResult', res);
      toast(res.message || 'Generation failed', 'error');
    }
  } catch (e) {
    showLessonPrepResult('lpResult', { error: e.message });
    toast(e.message, 'error');
  }
}

async function listLessonPrep() {
  var subject = document.getElementById('lpFilterSubject').value;
  var grade = document.getElementById('lpFilterGrade').value;
  var url = '/teacher/lesson-prep/list';
  var params = [];
  if (subject) params.push('subject=' + encodeURIComponent(subject));
  if (grade) params.push('grade=' + encodeURIComponent(grade));
  if (params.length) url += '?' + params.join('&');
  try {
    var res = await api('GET', url);
    if (res.code === 200 && res.data) {
      var tbody = document.getElementById('lpTableBody');
      tbody.innerHTML = res.data.map(function (item) {
        var statusClass = item.status === 'PUBLISHED' ? 'status-published' : 'status-draft';
        var statusText = item.status === 'PUBLISHED' ? '已发布' : (item.status === 'AI_GENERATED' ? 'AI已生成' : (item.status || '-'));
        var publishBtn = item.status !== 'PUBLISHED'
          ? '<button class="btn-success" onclick="publishLessonPrep(' + item.id + ')">发布</button>'
          : '';
        return '<tr>' +
          '<td>' + item.id + '</td>' +
          '<td>' + (item.topic || '-') + '</td>' +
          '<td>' + (item.subject || '-') + '</td>' +
          '<td>' + (item.grade || '-') + '</td>' +
          '<td><span class="status-badge ' + statusClass + '">' + statusText + '</span></td>' +
          '<td>' + (item.createTime || '-') + '</td>' +
          '<td class="actions">' +
            '<button class="btn-info" onclick="viewLessonPrep(' + item.id + ')">查看</button>' +
            publishBtn +
            '<button class="btn-danger" onclick="deleteLessonPrep(' + item.id + ')">删除</button>' +
          '</td>' +
          '</tr>';
      }).join('');
    } else {
      toast(res.message || 'Query failed', 'error');
    }
  } catch (e) {
    toast(e.message, 'error');
  }
}

async function viewLessonPrep(id) {
  try {
    var res = await api('GET', '/teacher/lesson-prep/' + id);
    showLessonPrepResult('lpResult', res.data || res);
  } catch (e) {
    toast(e.message, 'error');
  }
}

async function publishLessonPrep(id) {
  try {
    var res = await api('PUT', '/teacher/lesson-prep/publish/' + id);
    if (res.code === 200) {
      toast('Published!', 'success');
      listLessonPrep();
    } else {
      toast(res.message || 'Publish failed', 'error');
    }
  } catch (e) {
    toast(e.message, 'error');
  }
}

async function deleteLessonPrep(id) {
  if (!confirm('确定要删除这条备课记录吗？')) return;
  try {
    var res = await api('POST', '/teacher/lesson-prep/delete/' + id);
    if (res.code === 200) {
      toast('删除成功', 'success');
      listLessonPrep();
    } else {
      toast(res.message || '删除失败', 'error');
    }
  } catch (e) {
    toast(e.message, 'error');
  }
}

// ==================== Homework ====================
// 题目构建器数据
var hwQuestionsData = [];

// 初始化题目构建器（页面加载时调用）
function initQuestionBuilder() {
  hwQuestionsData = [];
  addQuestion();
}

// 题型标签映射
function getTypeLabel(type) {
  var map = { 'OBJECTIVE': '客观题', 'SUBJECTIVE': '主观题', 'FILL_BLANK': '填空题', 'CHOICE': '选择题' };
  return map[type] || type || '-';
}
function getTypeClass(type) {
  var map = { 'OBJECTIVE': 'hw-type-obj', 'SUBJECTIVE': 'hw-type-sub', 'FILL_BLANK': 'hw-type-fill', 'CHOICE': 'hw-type-choice' };
  return map[type] || 'hw-type-obj';
}

// 添加一道题目
function addQuestion() {
  hwQuestionsData.push({
    content: '',
    type: 'OBJECTIVE',
    score: 5,
    answer: '',
    options: ''
  });
  renderQuestionInputs();
}

// 删除一道题目
function removeQuestion(index) {
  hwQuestionsData.splice(index, 1);
  if (hwQuestionsData.length === 0) addQuestion();
  renderQuestionInputs();
}

// 渲染题目输入列表
function renderQuestionInputs() {
  var container = document.getElementById('hwQuestionList');
  var html = '';
  var types = [
    { value: 'OBJECTIVE', label: '客观题' },
    { value: 'SUBJECTIVE', label: '主观题' },
    { value: 'FILL_BLANK', label: '填空题' },
    { value: 'CHOICE', label: '选择题' }
  ];
  for (var i = 0; i < hwQuestionsData.length; i++) {
    var q = hwQuestionsData[i];
    var isChoice = q.type === 'CHOICE';
    var opts = '';
    for (var j = 0; j < types.length; j++) {
      opts += '<option value="' + types[j].value + '"' + (q.type === types[j].value ? ' selected' : '') + '>' + types[j].label + '</option>';
    }
    html += '<div class="hw-builder-card">';
    html += '<div class="hw-builder-header">';
    html += '<span class="hw-builder-num">第' + (i + 1) + '题</span>';
    html += '<select class="hw-builder-type" onchange="hwQuestionsData[' + i + '].type=this.value;renderQuestionInputs()">' + opts + '</select>';
    html += '<input class="hw-builder-score" type="number" min="1" value="' + q.score + '" placeholder="分值" onchange="hwQuestionsData[' + i + '].score=parseInt(this.value)||0" style="width:80px">';
    html += '<span style="font-size:12px;color:#999">分</span>';
    html += '<button type="button" class="hw-builder-del" onclick="removeQuestion(' + i + ')" title="删除">✕</button>';
    html += '</div>';
    html += '<div class="hw-builder-body">';
    html += '<textarea class="hw-builder-content" rows="2" placeholder="请输入题目内容" oninput="hwQuestionsData[' + i + '].content=this.value">' + escapeHtml(q.content) + '</textarea>';
    if (isChoice) {
      html += '<textarea class="hw-builder-options" rows="3" placeholder="选项（每行一个，如：&#10;A. 杜甫&#10;B. 李白&#10;C. 白居易&#10;D. 王维）" oninput="hwQuestionsData[' + i + '].options=this.value">' + escapeHtml(q.options || '') + '</textarea>';
    }
    html += '<input class="hw-builder-answer" placeholder="' + (isChoice ? '正确答案（如：B）' : '参考答案') + '" value="' + escapeHtml(q.answer) + '" oninput="hwQuestionsData[' + i + '].answer=this.value">';
    html += '</div></div>';
  }
  container.innerHTML = html;
}

// ==================== 提交作业表单（创建 / 修改） ====================
async function submitHomeworkForm() {
  var editId = document.getElementById('hwEditId').value;
  if (editId) {
    await updateHomework(editId);
  } else {
    await createHomework();
  }
}

async function createHomework() {
  // 收集题目数据
  for (var i = 0; i < hwQuestionsData.length; i++) {
    var q = hwQuestionsData[i];
    if (!q.content.trim()) return toast('第' + (i + 1) + '题内容不能为空', 'error');
    if (!q.score || q.score < 1) return toast('第' + (i + 1) + '题分值不能为0', 'error');
    if (q.type === 'CHOICE' && !q.options.trim()) return toast('第' + (i + 1) + '题（选择题）选项不能为空', 'error');
  }
  var user = JSON.parse(sessionStorage.getItem('user') || '{}');
  var teacherId = user.userId;
  if (!teacherId) return toast('Login expired, please login again', 'error');
  var questions = hwQuestionsData.map(function(q) {
    var fullContent = q.content.trim();
    if (q.type === 'CHOICE' && q.options.trim()) {
      fullContent = fullContent + '\n' + q.options.trim();
    }
    return {
      questionContent: fullContent,
      questionType: q.type,
      maxScore: q.score,
      referenceAnswer: q.answer.trim()
    };
  });
  var body = {
    title: document.getElementById('hwTitle').value,
    subject: document.getElementById('hwSubject').value,
    teacherId: teacherId,
    grade: document.getElementById('hwGrade').value,
    description: document.getElementById('hwDesc').value,
    questions: questions
  };
  try {
    var res = await api('POST', '/teacher/homework/create', body);
    renderHomeworkQuestions('hwCreateResult', res.data || res);
    if (res.code === 200) {
      toast('作业布置成功！', 'success');
      resetHomeworkForm();
      teacherListMyHomework();
      initQuestionBuilder();
    }
  } catch (e) {
    showHomeworkJson('hwCreateResult', { error: e.message });
    toast(e.message, 'error');
  }
}

async function updateHomework(id) {
  // 收集题目数据
  for (var i = 0; i < hwQuestionsData.length; i++) {
    var q = hwQuestionsData[i];
    if (!q.content.trim()) return toast('第' + (i + 1) + '题内容不能为空', 'error');
    if (!q.score || q.score < 1) return toast('第' + (i + 1) + '题分值不能为0', 'error');
    if (q.type === 'CHOICE' && !q.options.trim()) return toast('第' + (i + 1) + '题（选择题）选项不能为空', 'error');
  }
  var questions = hwQuestionsData.map(function(q) {
    var fullContent = q.content.trim();
    if (q.type === 'CHOICE' && q.options.trim()) {
      fullContent = fullContent + '\n' + q.options.trim();
    }
    return {
      questionContent: fullContent,
      questionType: q.type,
      maxScore: q.score,
      referenceAnswer: q.answer.trim()
    };
  });
  var body = {
    title: document.getElementById('hwTitle').value,
    subject: document.getElementById('hwSubject').value,
    grade: document.getElementById('hwGrade').value,
    description: document.getElementById('hwDesc').value,
    questions: questions
  };
  try {
    var res = await api('PUT', '/teacher/homework/' + id, body);
    renderHomeworkQuestions('hwCreateResult', res.data || res);
    if (res.code === 200) {
      toast('作业修改成功！', 'success');
      cancelEditHomework();
      teacherListMyHomework();
    }
  } catch (e) {
    showHomeworkJson('hwCreateResult', { error: e.message });
    toast(e.message, 'error');
  }
}

// ==================== 编辑作业 ====================
async function editHomework(id) {
  try {
    var res = await api('GET', '/teacher/homework/' + id);
    if (res.code !== 200 || !res.data) {
      return toast('获取作业详情失败', 'error');
    }
    var hw = res.data;

    // 填充表单
    document.getElementById('hwEditId').value = hw.id;
    document.getElementById('hwTitle').value = hw.title || '';
    document.getElementById('hwSubject').value = hw.subject || '';
    document.getElementById('hwGrade').value = hw.grade || '';
    document.getElementById('hwDesc').value = hw.description || '';

    // 切换到编辑模式
    document.getElementById('hwFormTitle').textContent = '✏️ 修改作业';
    document.getElementById('hwSubmitBtn').textContent = '保存修改';
    document.getElementById('hwSubmitBtn').className = 'btn btn-success';
    document.getElementById('hwCancelEditBtn').style.display = 'inline-block';

    // 解析现有题目填充到 hwQuestionsData
    var records = hw.answerRecords || [];
    hwQuestionsData = [];
    for (var i = 0; i < records.length; i++) {
      var r = records[i];
      var content = r.questionContent || '';
      var options = '';
      // 选择题：尝试从题目内容中分离选项
      if (r.questionType === 'CHOICE' && content.indexOf('\n') !== -1) {
        var lines = content.split('\n');
        var mainLines = [];
        var optLines = [];
        for (var j = 0; j < lines.length; j++) {
          var line = lines[j].trim();
          if (/^[A-D][.、]/.test(line)) {
            optLines.push(line);
          } else if (line) {
            mainLines.push(line);
          }
        }
        if (optLines.length > 0) {
          content = mainLines.join('\n');
          options = optLines.join('\n');
        }
      }
      hwQuestionsData.push({
        content: content,
        type: r.questionType || 'OBJECTIVE',
        score: r.maxScore || 1,
        answer: r.referenceAnswer || '',
        options: options
      });
    }
    if (hwQuestionsData.length === 0) addQuestion();
    renderQuestionInputs();

    // 滚动到表单顶部
    document.getElementById('page-homework').scrollIntoView({ behavior: 'smooth' });

    document.getElementById('hwCreateResult').style.display = 'none';
    document.getElementById('hwCreateResult').innerHTML = '';
  } catch (e) {
    toast('加载作业失败: ' + e.message, 'error');
  }
}

function cancelEditHomework() {
  resetHomeworkForm();
  document.getElementById('hwFormTitle').textContent = '布置作业';
  document.getElementById('hwSubmitBtn').textContent = '布置作业';
  document.getElementById('hwSubmitBtn').className = 'btn btn-primary';
  document.getElementById('hwCancelEditBtn').style.display = 'none';
  document.getElementById('hwCreateResult').style.display = 'none';
  document.getElementById('hwCreateResult').innerHTML = '';
  initQuestionBuilder();
}

function resetHomeworkForm() {
  document.getElementById('hwEditId').value = '';
  document.getElementById('hwTitle').value = '';
  document.getElementById('hwSubject').value = '';
  document.getElementById('hwGrade').value = '';
  document.getElementById('hwDesc').value = '';
}



async function submitAnswers() {
  var rawAnswers;
  try {
    rawAnswers = JSON.parse(document.getElementById('subAnswers').value);
  } catch (e) {
    return toast('Invalid answer JSON format', 'error');
  }
  // 映射前端字段 → 后端 DTO 字段
  var answers = rawAnswers.map(function(a) {
    return {
      answerRecordId: a.questionId,
      studentAnswer: a.studentAnswer
    };
  });
  var body = {
    homeworkId: Number(document.getElementById('subHwId').value),
    studentId: Number(document.getElementById('subStudentId').value),
    answers: answers
  };
  try {
    var res = await api('POST', '/teacher/homework/submit', body);
    renderAnswerRecords('subResult', res.data || res);
    if (res.code === 200) toast('Answers submitted!', 'success');
  } catch (e) {
    showHomeworkJson('subResult', { error: e.message });
    toast(e.message, 'error');
  }
}

async function aiMarkSingle() {
  var id = document.getElementById('aiMarkId').value;
  if (!id) return toast('Please enter answer record ID', 'error');
  try {
    toast('AI marking...', 'info');
    var res = await api('POST', '/teacher/homework/ai-mark/' + id);
    showResult('aiMarkResult', res.data || res);
    toast('Marking complete!', 'success');
  } catch (e) {
    showResult('aiMarkResult', { error: e.message });
    toast(e.message, 'error');
  }
}

async function aiMarkBatch() {
  var id = document.getElementById('aiBatchHwId').value;
  if (!id) return toast('Please enter homework ID', 'error');
  try {
    toast('Batch AI marking, please wait...', 'info');
    var res = await api('POST', '/teacher/homework/ai-mark/batch/' + id);
    showResult('aiMarkResult', res.data || res);
    toast('Batch marking complete!', 'success');
  } catch (e) {
    showResult('aiMarkResult', { error: e.message });
    toast(e.message, 'error');
  }
}

// ==================== 作业评价 ====================
var currentEvalHomeworkId = null;
var currentEvalStudentId = null;

async function loadStudentForEvaluation() {
  var hwId = parseInt(document.getElementById('evalHomeworkId').value);
  var stuId = parseInt(document.getElementById('evalStudentId').value);
  if (!hwId || !stuId) return toast('请输入作业ID和学生ID', 'error');

  currentEvalHomeworkId = hwId;
  currentEvalStudentId = stuId;

  // 隐藏旧结果
  document.getElementById('aiMarkResult').style.display = 'none';
  document.getElementById('evalResult').style.display = 'none';

  try {
    var res = await api('GET', '/teacher/homework/' + hwId);
    var data = res.data || res;
    var allRecords = data.answerRecords || [];
    // 筛选该学生的答题记录
    var studentRecords = allRecords.filter(function(r) { return r.studentId === stuId; });
    if (studentRecords.length === 0) {
      document.getElementById('evalAnswers').innerHTML = '<div style="color:#ff4d4f;padding:12px">该学生尚未提交此作业</div>';
      document.getElementById('evalGenerateBtn').style.display = 'none';
      return;
    }
    // 渲染答题情况
    var html = '<div class="hw-section-title">📋 ' + escapeHtml(data.title || '作业') + ' — 学生答题情况（共 ' + studentRecords.length + ' 题）</div>';
    studentRecords.forEach(function(r, i) {
      html += '<div class="hw-question-card" style="border-left:4px solid #1890ff">';
      html += '<div class="hw-q-header">';
      html += '<span class="hw-q-num">第' + (i + 1) + '题</span>';
      html += '<span class="hw-q-type">' + getTypeLabel(r.questionType) + '</span>';
      html += '<span class="hw-q-score">' + (r.finalScore != null ? r.finalScore + '/' + r.maxScore : '0/' + (r.maxScore || '-')) + ' 分</span>';
      html += '</div><div class="hw-q-body">';
      html += '<div class="hw-q-row"><span class="hw-q-label">题目</span><span class="hw-q-content">' + escapeHtml(r.questionContent || '-') + '</span></div>';
      html += '<div class="hw-q-row"><span class="hw-q-label">学生答案</span><span class="hw-q-content hw-q-stu">' + escapeHtml(r.studentAnswer || '（未作答）') + '</span></div>';
      if (r.referenceAnswer)
        html += '<div class="hw-q-row"><span class="hw-q-label">参考答案</span><span class="hw-q-content hw-q-ref">' + escapeHtml(r.referenceAnswer) + '</span></div>';
      html += '</div></div>';
    });
    document.getElementById('evalAnswers').innerHTML = html;
    document.getElementById('evalGenerateBtn').style.display = 'inline-block';
    toast('加载成功，可点击"AI 生成评语"或自行撰写', 'success');
  } catch (e) {
    document.getElementById('evalAnswers').innerHTML = '<div style="color:#ff4d4f;padding:12px">加载失败: ' + escapeHtml(e.message) + '</div>';
    toast(e.message, 'error');
  }
}

async function generateAiEvaluation() {
  if (!currentEvalHomeworkId || !currentEvalStudentId) return toast('请先加载学生答题', 'error');
  var btn = document.getElementById('evalGenerateBtn');
  btn.disabled = true;
  btn.textContent = '⏳ 生成中…';
  // 隐藏旧的批改结果，避免混淆显示
  document.getElementById('aiMarkResult').style.display = 'none';
  document.getElementById('evalResult').style.display = 'none';
  try {
    var res = await api('POST', '/teacher/homework/generate-evaluation?homeworkId=' + currentEvalHomeworkId + '&studentId=' + currentEvalStudentId);
    if (res.code === 200 && res.data) {
      // res.data 是后端 Result<String> 中的 data——就是评价文本字符串
      var evalText = (typeof res.data === 'string') ? res.data : JSON.stringify(res.data, null, 2);
      document.getElementById('evalContent').value = evalText;
      // 同时用结果框展示评价，便于查看
      var resultEl = document.getElementById('evalResult');
      resultEl.style.display = 'block';
      resultEl.innerHTML = '<div class="hw-section-title">✅ AI 综合评价</div><div style="white-space: pre-wrap; font-size: 14px; line-height: 1.8; padding: 14px 16px; background: #f6ffed; border: 1px solid #b7eb8f; border-radius: 8px; color: #333;">' + escapeHtml(evalText) + '</div>';
      toast('AI 评语已生成，可修改后保存', 'success');
    } else {
      toast(res.message || '生成失败', 'error');
    }
  } catch (e) {
    toast(e.message, 'error');
  } finally {
    btn.disabled = false;
    btn.textContent = '🤖 AI 生成评语';
  }
}

async function loadSavedEvaluation() {
  var hwId = parseInt(document.getElementById('evalHomeworkId').value);
  var stuId = parseInt(document.getElementById('evalStudentId').value);
  if (!hwId || !stuId) return toast('请输入作业ID和学生ID', 'error');
  currentEvalHomeworkId = hwId;
  currentEvalStudentId = stuId;
  // 隐藏旧结果
  document.getElementById('aiMarkResult').style.display = 'none';
  document.getElementById('evalResult').style.display = 'none';
  try {
    var res = await api('GET', '/teacher/homework/evaluation?homeworkId=' + hwId + '&studentId=' + stuId);
    if (res.code === 200 && res.data) {
      var evalText = res.data.evaluation || '';
      document.getElementById('evalContent').value = evalText;
      if (evalText) {
        var resultEl = document.getElementById('evalResult');
        resultEl.style.display = 'block';
        resultEl.innerHTML = '<div class="hw-section-title">📝 已保存的评价</div><div style="white-space: pre-wrap; font-size: 14px; line-height: 1.8; padding: 14px 16px; background: #fff7e6; border: 1px solid #ffd591; border-radius: 8px; color: #333;">' + escapeHtml(evalText) + '</div>';
      }
      toast('已加载已有评语，可编辑修改', 'success');
    } else {
      toast(res.message || '暂无保存的评语', 'info');
    }
  } catch (e) {
    toast(e.message, 'error');
  }
}

async function saveEvaluation() {
  var user = JSON.parse(sessionStorage.getItem('user') || '{}');
  var teacherId = user.userId;
  if (!teacherId) return toast('登录已过期，请重新登录', 'error');
  if (!currentEvalHomeworkId || !currentEvalStudentId) return toast('请先加载学生答题', 'error');
  var evaluation = document.getElementById('evalContent').value.trim();
  if (!evaluation) return toast('评价内容不能为空', 'error');
  document.getElementById('aiMarkResult').style.display = 'none';
  var body = {
    homeworkId: currentEvalHomeworkId,
    studentId: currentEvalStudentId,
    teacherId: teacherId,
    evaluation: evaluation
  };
  try {
    var res = await api('POST', '/teacher/homework/save-evaluation', body);
    if (res.code === 200) {
      var resultEl = document.getElementById('evalResult');
      resultEl.style.display = 'block';
      resultEl.innerHTML = '<div class="hw-section-title">💾 评价已保存</div><div style="white-space: pre-wrap; font-size: 14px; line-height: 1.8; padding: 14px 16px; background: #f6ffed; border: 1px solid #b7eb8f; border-radius: 8px; color: #333;">' + escapeHtml(evaluation) + '</div>';
      toast('评价保存成功！', 'success');
    } else {
      showResult('evalResult', res);
      toast(res.message || '保存失败', 'error');
    }
  } catch (e) {
    showResult('evalResult', { error: e.message });
    toast(e.message, 'error');
  }
}

// ==================== 手动批改 ====================
var currentManualMarkData = [];
var currentManualMarkHwId = null;
var currentManualMarkStuId = null;

async function loadManualMarkStudent() {
  var hwId = parseInt(document.getElementById('manualHwId').value);
  var stuId = parseInt(document.getElementById('manualStuId').value);
  if (!hwId || !stuId) return toast('请输入作业ID和学生ID', 'error');

  currentManualMarkHwId = hwId;
  currentManualMarkStuId = stuId;

  // 隐藏其他结果
  document.getElementById('aiMarkResult').style.display = 'none';
  document.getElementById('evalResult').style.display = 'none';
  document.getElementById('manualMarkResult').style.display = 'none';

  try {
    var res = await api('GET', '/teacher/homework/' + hwId + '/student/' + stuId);
    var data = res.data || res;
    var records = data.answerRecords || [];
    if (records.length === 0) {
      document.getElementById('manualMarkForm').innerHTML = '<div style="color:#ff4d4f;padding:12px">该学生尚未提交此作业</div>';
      document.getElementById('manualMarkSaveBtn').style.display = 'none';
      return;
    }
    currentManualMarkData = records;
    renderManualMarkForm(data);
    document.getElementById('manualMarkSaveBtn').style.display = 'inline-block';
    toast('加载成功，可修改分数后保存', 'success');
  } catch (e) {
    document.getElementById('manualMarkForm').innerHTML = '<div style="color:#ff4d4f;padding:12px">加载失败: ' + escapeHtml(e.message) + '</div>';
    toast(e.message, 'error');
  }
}

function renderManualMarkForm(data) {
  var el = document.getElementById('manualMarkForm');
  var records = currentManualMarkData;
  var html = '';
  html += '<div class="hw-section-title">📋 ' + escapeHtml(data.title || '作业') + ' — 手动批改（共 ' + records.length + ' 题）</div>';

  for (var i = 0; i < records.length; i++) {
    var r = records[i];
    var typeLabel = getTypeLabel(r.questionType);
    var currentScore = r.finalScore != null ? r.finalScore : (r.aiScore != null ? r.aiScore : 0);
    html += '<div class="hw-question-card" style="border-left:4px solid #722ed1">';
    html += '<div class="hw-q-header">';
    html += '<span class="hw-q-num">第' + (i + 1) + '题</span>';
    html += '<span class="hw-q-type">' + typeLabel + '</span>';
    html += '<span class="hw-q-score">满分 ' + (r.maxScore != null ? r.maxScore : '-') + ' 分</span>';
    if (r.isAiMarked) html += '<span class="hw-q-badge hw-q-ai">AI 已批改</span>';
    if (r.isManualMarked) html += '<span class="hw-q-badge hw-q-manual">教师已复核</span>';
    html += '</div><div class="hw-q-body">';
    html += '<div class="hw-q-row"><span class="hw-q-label">题目</span><span class="hw-q-content">' + escapeHtml(r.questionContent || '-') + '</span></div>';
    html += '<div class="hw-q-row"><span class="hw-q-label">学生答案</span><span class="hw-q-content hw-q-stu">' + escapeHtml(r.studentAnswer || '（未作答）') + '</span></div>';
    if (r.referenceAnswer)
      html += '<div class="hw-q-row"><span class="hw-q-label">参考答案</span><span class="hw-q-content hw-q-ref">' + escapeHtml(r.referenceAnswer) + '</span></div>';
    // 显示当前得分信息
    if (r.aiScore != null || r.finalScore != null) {
      html += '<div style="margin:8px 0;padding:8px 12px;background:#fafafa;border-radius:6px;font-size:13px;color:#666">';
      if (r.aiScore != null) html += 'AI评分: <b>' + r.aiScore + '</b> / ' + r.maxScore + '&nbsp;&nbsp;';
      if (r.finalScore != null) html += '当前最终得分: <b style="color:#722ed1">' + r.finalScore + '</b> / ' + r.maxScore;
      if (r.aiComment) html += '<br>AI评语: ' + escapeHtml(r.aiComment);
      html += '</div>';
    }
    // 手动打分区域
    html += '<div style="display:flex;align-items:center;gap:12px;margin-top:8px;flex-wrap:wrap">';
    html += '<label style="font-size:13px;color:#333;font-weight:500">手动评分:</label>';
    html += '<input type="number" class="manual-score-input" data-idx="' + i + '" data-record-id="' + r.id + '" min="0" max="' + (r.maxScore || 100) + '" value="' + currentScore + '" style="width:80px;padding:6px 8px;border:2px solid #722ed1;border-radius:4px;font-size:14px;text-align:center">';
    html += '<span style="font-size:13px;color:#999">/ ' + r.maxScore + ' 分</span>';
    html += '</div>';
    // 手动评语
    html += '<div style="margin-top:6px">';
    html += '<label style="font-size:13px;color:#333;font-weight:500">教师评语:</label>';
    html += '<textarea class="manual-comment-input" data-idx="' + i + '" rows="2" style="width:100%;padding:8px;border:1px solid #d9d9d9;border-radius:4px;font-size:13px;resize:vertical;margin-top:4px" placeholder="可选：填写对该题的评价..."></textarea>';
    html += '</div>';
    html += '</div></div>';
  }
  el.innerHTML = html;
}

async function saveAllManualMarks() {
  if (!currentManualMarkHwId || !currentManualMarkStuId) return toast('请先加载学生答题', 'error');

  var user = JSON.parse(sessionStorage.getItem('user') || '{}');
  var teacherId = user.userId;
  if (!teacherId) return toast('登录已过期，请重新登录', 'error');

  var scoreInputs = document.querySelectorAll('.manual-score-input');
  var commentInputs = document.querySelectorAll('.manual-comment-input');
  if (scoreInputs.length === 0) return toast('没有可批改的题目', 'error');

  var saveBtn = document.getElementById('manualMarkSaveBtn');
  saveBtn.disabled = true;
  saveBtn.textContent = '⏳ 保存中…';

  var successCount = 0;
  var failCount = 0;

  for (var i = 0; i < scoreInputs.length; i++) {
    var recordId = parseInt(scoreInputs[i].dataset.recordId);
    var manualScore = parseInt(scoreInputs[i].value);
    if (isNaN(manualScore) || manualScore < 0) {
      toast('第' + (i + 1) + '题分数无效，请检查', 'error');
      saveBtn.disabled = false;
      saveBtn.textContent = '💾 保存手动批改';
      return;
    }
    var manualComment = '';
    if (commentInputs[i]) {
      manualComment = commentInputs[i].value.trim();
    }
    var body = {
      answerRecordId: recordId,
      teacherId: teacherId,
      manualScore: manualScore,
      manualComment: manualComment
    };
    try {
      await api('POST', '/teacher/homework/manual-mark', body);
      successCount++;
    } catch (e) {
      failCount++;
    }
  }

  saveBtn.disabled = false;
  saveBtn.textContent = '💾 保存手动批改';

  var resultEl = document.getElementById('manualMarkResult');
  resultEl.style.display = 'block';
  if (failCount === 0) {
    resultEl.innerHTML = '<div class="hw-section-title">✅ 批改完成</div><div style="padding:12px 16px;color:#52c41a;background:#f6ffed;border-radius:8px">成功保存 ' + successCount + ' 道题的手动批改结果！</div>';
    toast('手动批改保存成功！共 ' + successCount + ' 题', 'success');
    // 刷新显示
    setTimeout(function() { loadManualMarkStudent(); }, 500);
  } else {
    resultEl.innerHTML = '<div class="hw-section-title">⚠️ 部分保存</div><div style="padding:12px 16px;color:#fa8c16;background:#fff7e6;border-radius:8px">成功 ' + successCount + ' / ' + (successCount + failCount) + ' 题，失败 ' + failCount + ' 题</div>';
  }
}

// ==================== Teacher: View Own Homeworks ====================
async function teacherListMyHomework() {
  var user = JSON.parse(sessionStorage.getItem('user') || '{}');
  var teacherId = user.userId;
  if (!teacherId) return;
  try {
    var res = await api('GET', '/teacher/homework/my?teacherId=' + teacherId);
    if (res.code === 200 && res.data) {
      var tbody = document.getElementById('hwMyTableBody');
      tbody.innerHTML = res.data.map(function(item) {
        var statusLower = (item.status || '').toLowerCase();
        var statusLabel = statusLower === 'published' ? '已发布' : (item.status || '-');
        var viewBtn = '<button class="btn-info" onclick="getHomeworkDetail(' + item.id + ')">查看</button>';
        var editBtn = '<button class="btn-primary" onclick="editHomework(' + item.id + ')" style="padding:4px 12px;font-size:12px">编辑</button>';
        var delBtn = '<button class="btn-danger" onclick="deleteHomeworkById(' + item.id + ')">删除</button>';
        return '<tr>' +
          '<td>' + item.id + '</td>' +
          '<td>' + escapeHtml(item.title || '-') + '</td>' +
          '<td>' + escapeHtml(item.subject || '-') + '</td>' +
          '<td>' + escapeHtml(item.grade || '-') + '</td>' +
          '<td>' + (item.totalScore != null ? item.totalScore + ' 分' : '-') + '</td>' +
          '<td><span class="status-badge status-published">' + statusLabel + '</span></td>' +
          '<td>' + escapeHtml(formatDateTime(item.createTime)) + '</td>' +
          '<td class="actions">' + viewBtn + editBtn + delBtn + '</td>' +
          '</tr>';
      }).join('');
    }
  } catch (e) {
    document.getElementById('hwMyTableBody').innerHTML = '<tr><td colspan="8" style="text-align:center;color:#ff4d4f">加载失败: ' + escapeHtml(e.message) + '</td></tr>';
  }
}

function teacherAutoLoadSubmissions() {
  setTimeout(function() {
    var user = JSON.parse(sessionStorage.getItem('user') || '{}');
    var teacherId = user.userId;
    if (!teacherId) return;
    teacherViewSubmissions(teacherId);
  }, 500);
}

// ==================== Teacher: View Student Submissions (Grouped by Class) ====================
async function teacherViewSubmissions(teacherId) {
  if (!teacherId) {
    teacherId = document.getElementById('tchSubHwId') ? document.getElementById('tchSubHwId').value : null;
  }
  if (!teacherId) return;
  try {
    var res = await api('GET', '/teacher/homework/submissions?teacherId=' + teacherId);
    if (res.code === 200 && res.data) {
      renderSubmissionsGrouped('tchSubResult', res.data);
    } else {
      document.getElementById('tchSubResult').style.display = 'none';
    }
  } catch (e) {
    document.getElementById('tchSubResult').style.display = 'none';
  }
}

function renderSubmissionsGrouped(elId, data) {
  var el = document.getElementById(elId);
  var emptyEl = document.getElementById('tchSubEmpty');
  if (!data || data.length === 0) {
    el.style.display = 'none';
    if (emptyEl) emptyEl.style.display = 'block';
    return;
  }
  if (emptyEl) emptyEl.style.display = 'none';
  el.style.display = 'block';
  el.style.fontFamily = "'Segoe UI','Microsoft YaHei',sans-serif";
  el.style.whiteSpace = 'normal';
  el.style.background = 'transparent';
  el.style.padding = '0';
  el.style.maxHeight = 'none';
  el.style.fontSize = '14px';

  // 按班级分组
  var classGroups = {};
  data.forEach(function(item) {
    var cls = item.studentClassName || '';
    if (!classGroups[cls]) classGroups[cls] = [];
    classGroups[cls].push(item);
  });

  var html = '';
  var classNames = Object.keys(classGroups).sort();
  classNames.forEach(function(className) {
    var items = classGroups[className];
    // 优先使用学生年级，其次作业年级
    var grade = items[0].studentGrade || items[0].grade || '';
    html += '<div class="hw-section-title" style="background:#f0f5ff;border-left:4px solid #1890ff;font-size:16px">📚 ' + escapeHtml(className) + (grade ? ' (' + escapeHtml(grade) + ')' : '') + ' — ' + items.length + ' 份提交</div>';

    items.forEach(function(item) {
      var records = item.records || [];
      var totalScore = 0;
      var scored = 0;
      records.forEach(function(r) {
        if (r.finalScore != null) scored += r.finalScore;
        totalScore += (r.maxScore || 0);
      });
      html += '<div style="background:#fff;border:1px solid #e8e8e8;border-radius:8px;padding:12px 16px;margin:8px 0">';
      html += '<div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px">';
      // 学生姓名显示
      html += '<span style="font-weight:600">👤 ' + escapeHtml(item.studentName || '') + '</span>';
      html += '<span style="font-size:13px;color:#666">作业: ' + escapeHtml(item.homeworkTitle || '') + '</span>';
      if (totalScore > 0) {
        var pct = scored / Math.max(totalScore, 1);
        html += '<span style="font-weight:600;color:' + (pct >= 0.6 ? '#52c41a' : '#ff4d4f') + '">得分: ' + scored + ' / ' + totalScore + '</span>';
      }
      html += '</div>';

      for (var j = 0; j < records.length; j++) {
        html += buildAnswerCard(records[j], j);
      }
      html += '</div>';
    });
  });

  el.innerHTML = html;
}

// ==================== Teacher: AI Marking ====================
var currentUnmarkedData = [];

async function searchTeacherForAI() {
  var keyword = document.getElementById('aiTeacherSearch').value.trim();
  if (!keyword) return toast('请输入教师ID或用户名', 'error');
  try {
    var res = await api('GET', '/auth/teachers/search?keyword=' + encodeURIComponent(keyword));
    if (res.code === 200 && res.data) {
      renderTeacherListForAI(res.data);
    } else {
      toast(res.message || '未找到教师', 'error');
    }
  } catch (e) {
    toast(e.message, 'error');
  }
}

function renderTeacherListForAI(teachers) {
  var el = document.getElementById('aiTeacherList');
  if (!teachers || teachers.length === 0) {
    el.innerHTML = '<div style="color:#999;padding:8px">未找到匹配的教师</div>';
    return;
  }
  var html = '<div style="font-size:14px;font-weight:600;margin-bottom:6px">选择教师：</div>';
  teachers.forEach(function(t) {
    html += '<button class="btn-info" style="width:auto;margin:4px;padding:6px 16px;font-size:13px" onclick="loadUnmarkedHomework(' + t.id + ',\'' + escapeHtml(t.username || '') + '\')">' + escapeHtml(t.username) + ' (ID:' + t.id + ', ' + escapeHtml(t.subject || '-') + ')</button>';
  });
  el.innerHTML = html;
}

async function loadUnmarkedHomework(teacherId, teacherName) {
  try {
    toast('正在加载未批改作业…', 'info');
    var res = await api('GET', '/teacher/homework/unmarked?teacherId=' + teacherId);
    if (res.code === 200 && res.data) {
      currentUnmarkedData = res.data;
      renderUnmarkedList(currentUnmarkedData, teacherName);
    } else {
      toast(res.message || '加载失败', 'error');
    }
  } catch (e) {
    toast(e.message, 'error');
  }
}

function renderUnmarkedList(data, teacherName) {
  var el = document.getElementById('aiUnmarkedList');
  var btn = document.getElementById('aiMarkSelectedBtn');
  if (!data || data.length === 0) {
    el.innerHTML = '<div style="color:#999;padding:12px;text-align:center">🎉 该教师没有待批改的主观题！</div>';
    btn.style.display = 'none';
    return;
  }
  btn.style.display = 'inline-block';
  var html = '<div class="hw-section-title">📝 ' + (teacherName ? escapeHtml(teacherName) + ' — ' : '') + '共 ' + data.length + ' 道待批改主观题</div>';
  html += '<div style="margin-bottom:8px"><label style="cursor:pointer;font-size:13px"><input type="checkbox" onchange="toggleSelectAll(this)" style="margin-right:4px"> 全选 / 取消全选</label></div>';
  data.forEach(function(item, idx) {
    html += '<div class="hw-question-card" style="border-left:4px solid #faad14">';
    html += '<div class="hw-q-header">';
    html += '<span class="hw-q-num"><input type="checkbox" class="ai-mark-check" data-idx="' + idx + '" checked style="margin-right:4px">第' + (idx + 1) + '题</span>';
    html += '<span class="hw-q-type hw-type-sub">主观题</span>';
    html += '<span class="hw-q-score">' + (item.maxScore || '-') + ' 分</span>';
    html += '<span style="font-size:12px;color:#666;margin-left:8px">' + escapeHtml(item.homeworkTitle || '') + '</span>';
    html += '</div><div class="hw-q-body">';
    html += '<div class="hw-q-row"><span class="hw-q-label">学生</span><span class="hw-q-content">' + escapeHtml(item.studentName || item.studentUsername || '学生' + item.studentId) + ' (' + escapeHtml(item.studentClassName || '') + ')</span></div>';
    html += '<div class="hw-q-row"><span class="hw-q-label">题目</span><span class="hw-q-content">' + escapeHtml(item.questionContent || '-') + '</span></div>';
    html += '<div class="hw-q-row"><span class="hw-q-label">学生答案</span><span class="hw-q-content hw-q-stu">' + escapeHtml(item.studentAnswer || '（未作答）') + '</span></div>';
    if (item.referenceAnswer)
      html += '<div class="hw-q-row"><span class="hw-q-label">参考答案</span><span class="hw-q-content hw-q-ref">' + escapeHtml(item.referenceAnswer) + '</span></div>';
    html += '</div></div>';
  });
  el.innerHTML = html;
}

function toggleSelectAll(cb) {
  document.querySelectorAll('.ai-mark-check').forEach(function(c) { c.checked = cb.checked; });
}

function getSelectedMarkIds() {
  var ids = [];
  document.querySelectorAll('.ai-mark-check').forEach(function(c) {
    if (c.checked) {
      var idx = parseInt(c.dataset.idx);
      if (currentUnmarkedData[idx]) ids.push(currentUnmarkedData[idx].id);
    }
  });
  return ids;
}

async function aiMarkSelected() {
  var ids = getSelectedMarkIds();
  if (ids.length === 0) return toast('请至少选择一道题目', 'error');
  try {
    toast('AI正在批改 ' + ids.length + ' 道题目…', 'info');
    var res = await api('POST', '/teacher/homework/ai-mark/selected', ids);
    showResult('aiMarkResult', res.data || res);
    if (res.code === 200) {
      toast('AI批改完成！成功 ' + (res.data.markedCount || ids.length) + ' / ' + ids.length, 'success');
      // 刷新列表（移除已批改的）
      var markedIds = new Set(ids);
      currentUnmarkedData = currentUnmarkedData.filter(function(item) { return !markedIds.has(item.id); });
      renderUnmarkedList(currentUnmarkedData);
    } else {
      toast(res.message || '批改失败', 'error');
    }
  } catch (e) {
    showResult('aiMarkResult', { error: e.message });
    toast(e.message, 'error');
  }
}

async function getHomeworkDetail(id) {
  if (!id) {
    var el = document.getElementById('hwDetailId');
    if (el) id = el.value;
  }
  if (!id) return;
  try {
    var res = await api('GET', '/teacher/homework/' + id);
    renderHomeworkQuestions('hwDetail', res.data || res);
  } catch (e) {
    showHomeworkJson('hwDetail', { error: e.message });
    toast(e.message, 'error');
  }
}

async function deleteHomeworkById(id) {
  if (!id) return toast('无效的作业ID', 'error');
  if (!confirm('确定要删除该作业吗？此操作不可撤销。')) return;
  try {
    var res = await api('DELETE', '/teacher/homework/' + id);
    if (res.code === 200) {
      document.getElementById('hwDetail').style.display = 'none';
      document.getElementById('hwDetail').innerHTML = '';
      toast('作业已删除', 'success');
      teacherListMyHomework();
    } else {
      toast(res.message || '删除失败', 'error');
    }
  } catch (e) {
    toast(e.message, 'error');
  }
}

// ==================== Student: Homework ====================
var currentStudentHomeworkId = null;
var currentStudentHomeworkRecords = [];
// 缓存每份作业的提交状态，供详情页判断是否允许提交
var studentHomeworkStatusMap = {};

async function studentListHomework() {
  var user = JSON.parse(sessionStorage.getItem('user') || '{}');
  var studentId = user.userId;
  var studentName = user.name || user.username || '';
  var studentClass = user.className || '';
  if (!studentId) return toast('登录已过期，请重新登录', 'error');
  // 显示学生身份信息
  var headerEl = document.getElementById('shwStudentInfo');
  if (headerEl) {
    headerEl.textContent = '👤 ' + escapeHtml(studentClass) + ' ' + escapeHtml(studentName);
    headerEl.style.display = 'block';
  }
  try {
    var res = await api('GET', '/teacher/homework/student-list?studentId=' + studentId);
    if (res.code === 200 && res.data) {
      var tbody = document.getElementById('shwTableBody');
      studentHomeworkStatusMap = {};
      tbody.innerHTML = res.data.map(function(item) {
        studentHomeworkStatusMap[item.id] = item.submissionStatus;
        var statusText = '';
        var statusStyle = '';
        var subStatus = item.submissionStatus;
        if (subStatus === 'NOT_SUBMITTED') {
          statusText = '未交';
          statusStyle = 'background:#fff2f0;color:#ff4d4f;border:1px solid #ffccc7';
        } else if (subStatus === 'SUBMITTED') {
          statusText = '已交';
          statusStyle = 'background:#fff7e6;color:#fa8c16;border:1px solid #ffd591';
        } else if (subStatus === 'REVIEWING') {
          statusText = '审批中';
          statusStyle = 'background:#e6f7ff;color:#1890ff;border:1px solid #91d5ff';
        } else if (subStatus === 'GRADED') {
          statusText = '已完成';
          statusStyle = 'background:#f6ffed;color:#52c41a;border:1px solid #b7eb8f';
        } else {
          statusText = subStatus || '-';
          statusStyle = '';
        }
        // 审批中和已完成的作业不能修改，按钮文字和样式不同
        var canEdit = subStatus !== 'REVIEWING' && subStatus !== 'GRADED';
        var btnHtml = canEdit
          ? '<button class="btn-info" onclick="studentViewHomework(' + item.id + ')">查看/提交</button>'
          : '<button class="btn" style="width:auto;background:#f0f0f0;color:#999;cursor:pointer" onclick="studentViewHomework(' + item.id + ')">查看详情</button>';
        return '<tr>' +
          '<td>' + item.id + '</td>' +
          '<td>' + escapeHtml(item.title || '-') + '</td>' +
          '<td>' + escapeHtml(item.subject || '-') + '</td>' +
          '<td>' + (item.totalScore != null ? item.totalScore + ' 分' : '-') + '</td>' +
          '<td>' + escapeHtml(item.teacherName || '-') + '</td>' +
          '<td><span style="display:inline-block;padding:2px 10px;border-radius:4px;font-size:12px;font-weight:500;' + statusStyle + '">' + statusText + '</span></td>' +
          '<td>' + escapeHtml(formatDateTime(item.createTime)) + '</td>' +
          '<td class="actions">' + btnHtml + '</td>' +
          '</tr>';
      }).join('');
    } else {
      toast(res.message || '查询失败', 'error');
    }
  } catch (e) {
    toast(e.message, 'error');
  }
}

async function studentViewHomework(idParam) {
  var id = idParam || document.getElementById('shwDetailId').value;
  if (!id) return toast('请选择一份作业', 'error');
  // 检查该作业的提交状态
  var subStatus = studentHomeworkStatusMap[id] || '';
  var isLocked = subStatus === 'REVIEWING' || subStatus === 'GRADED';
  try {
    var user = JSON.parse(sessionStorage.getItem('user') || '{}');
    var studentId = user.userId;
    // 已交/审批中/已完成的学生都使用学生专用接口（含自己的答题记录+教师评价）
    var useStudentEndpoint = subStatus === 'SUBMITTED' || subStatus === 'REVIEWING' || subStatus === 'GRADED';
    var url = useStudentEndpoint
      ? '/teacher/homework/' + id + '/student/' + studentId
      : '/teacher/homework/' + id;
    var res = await api('GET', url);
    var data = res.data || res;
    currentStudentHomeworkId = id;
    // 隐藏列表卡片，显示详情卡片
    document.getElementById('shwListCard').style.display = 'none';
    document.getElementById('shwDetailCard').style.display = 'block';
    if (useStudentEndpoint) {
      // 已提交的作业：显示学生自己的答题记录（含分数、AI评语）+ 教师评价（若有）
      var allRecords = data.answerRecords || [];
      currentStudentHomeworkRecords = allRecords;
      renderStudentGradedDetail('shwDetail', data, subStatus);
    } else {
      // 未提交：显示模板题目用于答题
      var allRecords = data.answerRecords || [];
      var templateRecords = allRecords.filter(function(r) { return r.studentId === 0 || r.studentId == null; });
      currentStudentHomeworkRecords = templateRecords.length > 0 ? templateRecords : allRecords;
      var detailData = JSON.parse(JSON.stringify(data));
      detailData.answerRecords = currentStudentHomeworkRecords;
      renderStudentHomeworkDetail('shwDetail', detailData);
    }
    // 根据状态决定是否显示答案填写区域
    if (isLocked) {
      document.getElementById('shwSubmitArea').style.display = 'none';
      // 显示状态提示
      var statusMsg = subStatus === 'GRADED' ? '✅ 该作业老师已批改完成，无法修改答案' : '⏳ 该作业正在审批中，暂时无法修改答案';
      var statusEl = document.getElementById('shwStatusMsg');
      if (!statusEl) {
        statusEl = document.createElement('div');
        statusEl.id = 'shwStatusMsg';
        document.getElementById('shwDetailCard').appendChild(statusEl);
      }
      statusEl.style.display = 'block';
      statusEl.style.cssText = 'margin-top:16px;padding:12px 16px;background:#f0f5ff;border:1px solid #adc6ff;border-radius:8px;color:#1d39c4;font-size:14px;font-weight:500';
      statusEl.textContent = statusMsg;
    } else {
      var statusEl = document.getElementById('shwStatusMsg');
      if (statusEl) statusEl.style.display = 'none';
      if (useStudentEndpoint) {
        // 已提交但未锁定：也隐藏提交区域，显示"已提交，等待批改"
        document.getElementById('shwSubmitArea').style.display = 'none';
        if (!statusEl) {
          statusEl = document.createElement('div');
          statusEl.id = 'shwStatusMsg';
          document.getElementById('shwDetailCard').appendChild(statusEl);
        }
        statusEl.style.display = 'block';
        statusEl.style.cssText = 'margin-top:16px;padding:12px 16px;background:#fff7e6;border:1px solid #ffd591;border-radius:8px;color:#ad6800;font-size:14px;font-weight:500';
        statusEl.textContent = '📤 你已提交此作业，等待老师批改中。如需重新提交，请联系老师。';
      } else {
        // 未提交：渲染答案填写区域
        renderStudentAnswerInputs(currentStudentHomeworkRecords);
        document.getElementById('shwSubmitArea').style.display = 'block';
      }
    }
  } catch (e) {
    showHomeworkJson('shwDetail', { error: e.message });
    toast(e.message, 'error');
  }
}

function studentBackToList() {
  document.getElementById('shwListCard').style.display = '';
  document.getElementById('shwDetailCard').style.display = 'none';
  document.getElementById('shwDetail').style.display = 'none';
  document.getElementById('shwSubmitArea').style.display = 'none';
  document.getElementById('shwSubmitResult').style.display = 'none';
  var statusEl = document.getElementById('shwStatusMsg');
  if (statusEl) statusEl.style.display = 'none';
  currentStudentHomeworkId = null;
  currentStudentHomeworkRecords = null;
}

function renderStudentHomeworkDetail(elId, data) {
  var el = document.getElementById(elId);
  el.style.display = 'block';
  el.style.fontFamily = "'Segoe UI','Microsoft YaHei',sans-serif";
  el.style.whiteSpace = 'normal';
  el.style.background = 'transparent';
  el.style.padding = '0';
  el.style.maxHeight = 'none';
  el.style.fontSize = '14px';
  if (!data || data.error) {
    el.innerHTML = '<div class="hw-section-title">错误</div><div style="padding:14px 16px;color:#ff4d4f;">' + escapeHtml(JSON.stringify(data)) + '</div>';
    return;
  }
  var user = JSON.parse(sessionStorage.getItem('user') || '{}');
  var studentName = user.name || user.username || '';
  var studentClass = user.className || '';
  var records = data.answerRecords || [];
  var html = '';
  html += '<div class="hw-section-title">📋 作业详情</div>';
  html += '<div class="hw-info-bar">';
  html += '<div class="hw-info-item"><span class="hw-label">标题</span><span class="hw-value">' + escapeHtml(data.title || '-') + '</span></div>';
  html += '<div class="hw-info-item"><span class="hw-label">学科</span><span class="hw-value">' + escapeHtml(data.subject || '-') + '</span></div>';
  html += '<div class="hw-info-item"><span class="hw-label">总分</span><span class="hw-value">' + (data.totalScore != null ? data.totalScore : '-') + ' 分</span></div>';
  html += '<div class="hw-info-item"><span class="hw-label">布置教师</span><span class="hw-value">' + escapeHtml(data.teacherName || '-') + '</span></div>';
  html += '<div class="hw-info-item"><span class="hw-label">提交学生</span><span class="hw-value">' + escapeHtml(studentClass) + ' ' + escapeHtml(studentName) + '</span></div>';
  if (data.description) html += '<div class="hw-info-item hw-info-full"><span class="hw-label">描述</span><span class="hw-value">' + escapeHtml(data.description) + '</span></div>';
  html += '</div>';
  if (records.length === 0) {
    html += '<div style="padding:16px;color:#999;text-align:center;background:#fafafa;border-radius:0 0 8px 8px;">暂无题目数据</div>';
  } else {
    html += '<div class="hw-section-title" style="border-radius:0;">📝 题目列表（共 ' + records.length + ' 题）</div>';
    for (var i = 0; i < records.length; i++) {
      var r = records[i];
      var typeLabel = getTypeLabel(r.questionType);
      var typeClass = getTypeClass(r.questionType);
      html += '<div class="hw-question-card">';
      html += '<div class="hw-q-header">';
      html += '<span class="hw-q-num">第' + (i + 1) + '题</span>';
      html += '<span class="hw-q-type ' + typeClass + '">' + typeLabel + '</span>';
      html += '<span class="hw-q-score">' + (r.maxScore != null ? r.maxScore : '-') + ' 分</span>';
      html += '</div><div class="hw-q-body">';
      html += '<div class="hw-q-row"><span class="hw-q-label">题目</span><span class="hw-q-content">' + escapeHtml(r.questionContent || '-') + '</span></div>';
      html += '</div></div>';
    }
  }
  el.innerHTML = html;
}

function renderStudentGradedDetail(elId, data, subStatus) {
  var el = document.getElementById(elId);
  el.style.display = 'block';
  el.style.fontFamily = "'Segoe UI','Microsoft YaHei',sans-serif";
  el.style.whiteSpace = 'normal';
  el.style.background = 'transparent';
  el.style.padding = '0';
  el.style.maxHeight = 'none';
  el.style.fontSize = '14px';
  if (!data || data.error) {
    el.innerHTML = '<div class="hw-section-title">错误</div><div style="padding:14px 16px;color:#ff4d4f;">' + escapeHtml(JSON.stringify(data)) + '</div>';
    return;
  }
  subStatus = subStatus || 'SUBMITTED';
  var statusTitleMap = {
    'SUBMITTED': '作业详情（已提交）',
    'REVIEWING': '作业详情（审批中）',
    'GRADED': '作业详情（已完成）'
  };
  var user = JSON.parse(sessionStorage.getItem('user') || '{}');
  var studentName = user.name || user.username || '';
  var studentClass = user.className || '';
  var records = data.answerRecords || [];
  var html = '';
  html += '<div class="hw-section-title">📋 ' + (statusTitleMap[subStatus] || '作业详情') + '</div>';
  html += '<div class="hw-info-bar">';
  html += '<div class="hw-info-item"><span class="hw-label">标题</span><span class="hw-value">' + escapeHtml(data.title || '-') + '</span></div>';
  html += '<div class="hw-info-item"><span class="hw-label">学科</span><span class="hw-value">' + escapeHtml(data.subject || '-') + '</span></div>';
  html += '<div class="hw-info-item"><span class="hw-label">总分</span><span class="hw-value">' + (data.totalScore != null ? data.totalScore : '-') + ' 分</span></div>';
  html += '<div class="hw-info-item"><span class="hw-label">布置教师</span><span class="hw-value">' + escapeHtml(data.teacherName || '-') + '</span></div>';
  html += '<div class="hw-info-item"><span class="hw-label">提交学生</span><span class="hw-value">' + escapeHtml(studentClass) + ' ' + escapeHtml(studentName) + '</span></div>';
  if (data.description) html += '<div class="hw-info-item hw-info-full"><span class="hw-label">描述</span><span class="hw-value">' + escapeHtml(data.description) + '</span></div>';
  html += '</div>';
  // 计算总分
  var totalEarned = 0;
  var totalMax = 0;
  if (records.length === 0) {
    html += '<div style="padding:16px;color:#999;text-align:center;background:#fafafa;border-radius:0 0 8px 8px;">暂无答题记录</div>';
  } else {
    html += '<div class="hw-section-title" style="border-radius:0;">📝 答题记录（共 ' + records.length + ' 题）</div>';
    for (var i = 0; i < records.length; i++) {
      var r = records[i];
      var typeLabel = getTypeLabel(r.questionType);
      var typeClass = getTypeClass(r.questionType);
      if (r.finalScore != null) totalEarned += Number(r.finalScore);
      if (r.maxScore != null) totalMax += Number(r.maxScore);
      html += '<div class="hw-question-card">';
      html += '<div class="hw-q-header">';
      html += '<span class="hw-q-num">第' + (i + 1) + '题</span>';
      html += '<span class="hw-q-type ' + typeClass + '">' + typeLabel + '</span>';
      html += '<span class="hw-q-score">' + (r.maxScore != null ? r.maxScore : '-') + ' 分</span>';
      if (r.isAiMarked) html += '<span class="hw-q-badge hw-q-ai">AI 已批改</span>';
      if (r.isManualMarked) html += '<span class="hw-q-badge hw-q-manual">教师已复核</span>';
      html += '</div><div class="hw-q-body">';
      html += '<div class="hw-q-row"><span class="hw-q-label">题目</span><span class="hw-q-content">' + escapeHtml(r.questionContent || '-') + '</span></div>';
      if (r.studentAnswer != null && r.studentAnswer !== '')
        html += '<div class="hw-q-row"><span class="hw-q-label">你的答案</span><span class="hw-q-content hw-q-stu">' + escapeHtml(r.studentAnswer) + '</span></div>';
      if (r.referenceAnswer)
        html += '<div class="hw-q-row"><span class="hw-q-label">参考答案</span><span class="hw-q-content hw-q-ref">' + escapeHtml(r.referenceAnswer) + '</span></div>';
      if (r.finalScore != null || r.aiScore != null) {
        html += '<div class="hw-q-score-row">';
        if (r.aiScore != null) {
          var pct = r.maxScore > 0 ? Math.round(r.aiScore / r.maxScore * 100) : 0;
          var c = pct >= 80 ? '#52c41a' : pct >= 50 ? '#faad14' : '#ff4d4f';
          html += '<div class="hw-q-score-tag"><span class="hw-q-label">AI 评分</span><span class="hw-q-score-val" style="color:' + c + '">' + r.aiScore + ' / ' + r.maxScore + '</span></div>';
        }
        if (r.finalScore != null)
          html += '<div class="hw-q-score-tag"><span class="hw-q-label">最终得分</span><span class="hw-q-score-val hw-q-final">' + r.finalScore + ' / ' + r.maxScore + '</span></div>';
        html += '</div>';
      }
      if (r.aiComment)
        html += '<div class="hw-q-row"><span class="hw-q-label">AI 评语</span><span class="hw-q-content hw-q-comment">' + escapeHtml(r.aiComment) + '</span></div>';
      if (r.manualComment)
        html += '<div class="hw-q-row"><span class="hw-q-label">教师评语</span><span class="hw-q-content" style="background:#fff7e6;border-left:3px solid #fa8c16;padding:10px 14px;border-radius:6px">' + escapeHtml(r.manualComment) + '</span></div>';
      if (r.errorAnalysis)
        html += '<div class="hw-q-row"><span class="hw-q-label">错误分析</span><span class="hw-q-content hw-q-error">' + escapeHtml(r.errorAnalysis) + '</span></div>';
      html += '</div></div>';
    }
    // 总分汇总
    if (totalMax > 0) {
      var overallPct = Math.round(totalEarned / totalMax * 100);
      var overallColor = overallPct >= 80 ? '#52c41a' : overallPct >= 50 ? '#faad14' : '#ff4d4f';
      html += '<div style="margin-top:16px;padding:14px 16px;background:#f6ffed;border:1px solid #b7eb8f;border-radius:8px;display:flex;align-items:center;gap:16px">';
      html += '<span style="font-weight:600;font-size:15px">📊 总得分</span>';
      html += '<span style="font-size:24px;font-weight:700;color:' + overallColor + '">' + totalEarned + '</span>';
      html += '<span style="font-size:16px;color:#999">/ ' + totalMax + ' 分</span>';
      html += '<span style="font-size:14px;color:' + overallColor + '">（' + overallPct + '%）</span>';
      html += '</div>';
    }
  }
  // 教师综合评价（任何已提交状态都应该展示，只要评价存在）
  if (data.evaluation) {
    html += '<div style="margin-top:20px">';
    html += '<div class="hw-section-title">💬 教师评语</div>';
    html += '<div style="white-space:pre-wrap;font-size:14px;line-height:1.8;padding:16px;background:#fff7e6;border:1px solid #ffd591;border-radius:8px;color:#333">' + escapeHtml(data.evaluation) + '</div>';
    html += '</div>';
  }
  el.innerHTML = html;
}

function renderStudentAnswerInputs(records) {
  var container = document.getElementById('shwAnswerInputs');
  var html = '';
  for (var i = 0; i < records.length; i++) {
    var r = records[i];
    var typeLabel = getTypeLabel(r.questionType);
    html += '<div class="hw-question-card" style="border-left:4px solid #52c41a">';
    html += '<div class="hw-q-header">';
    html += '<span class="hw-q-num">第' + (i + 1) + '题</span>';
    html += '<span class="hw-q-type">' + typeLabel + '</span>';
    html += '<span class="hw-q-score">' + (r.maxScore != null ? r.maxScore : '-') + ' 分</span>';
    html += '</div><div class="hw-q-body">';
    html += '<div class="hw-q-row"><span class="hw-q-label">题目</span><span class="hw-q-content">' + escapeHtml(r.questionContent || '-') + '</span></div>';
    html += '<input type="hidden" class="shw-record-id" value="' + r.id + '">';
    html += '<textarea class="hw-builder-content shw-answer-input" rows="2" style="width:100%;margin-top:8px" placeholder="请输入你的答案"></textarea>';
    html += '</div></div>';
  }
  container.innerHTML = html;
}

async function studentSubmitAnswers() {
  var user = JSON.parse(sessionStorage.getItem('user') || '{}');
  var studentId = user.userId;
  if (!studentId) return toast('登录已过期，请重新登录', 'error');
  if (!currentStudentHomeworkId) return toast('请先查看作业详情', 'error');
  // 收集答案
  var recordIds = document.querySelectorAll('.shw-record-id');
  var answerInputs = document.querySelectorAll('.shw-answer-input');
  var answers = [];
  for (var i = 0; i < recordIds.length; i++) {
    var recId = Number(recordIds[i].value);
    var answer = answerInputs[i].value.trim();
    if (!answer) return toast('第' + (i + 1) + '题答案不能为空', 'error');
    answers.push({ answerRecordId: recId, studentAnswer: answer });
  }
  var body = {
    homeworkId: Number(currentStudentHomeworkId),
    studentId: studentId,
    answers: answers
  };
  try {
    var res = await api('POST', '/teacher/homework/submit', body);
    renderAnswerRecords('shwSubmitResult', res.data || res);
    if (res.code === 200) toast('答案提交成功!', 'success');
  } catch (e) {
    showHomeworkJson('shwSubmitResult', { error: e.message });
    toast(e.message, 'error');
  }
}


