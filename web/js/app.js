const API = "/api/projects";
const table = document.getElementById("projectTable");
const form = document.getElementById("projectForm");
const msg = document.getElementById("message");
const submitBtn = document.getElementById("submitBtn");

async function request(url, options = {}) {
  const res = await fetch(url, {
    headers: { "Content-Type": "application/json" },
    ...options
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.message || "请求失败");
  }
  return data;
}

function setMessage(text, isError = false) {
  msg.textContent = text || "";
  msg.style.color = isError ? "#dc2626" : "#0f766e";
}

function formData() {
  return {
    name: document.getElementById("name").value.trim(),
    description: document.getElementById("description").value.trim(),
    status: document.getElementById("status").value,
    level: document.getElementById("level").value,
    startDate: document.getElementById("startDate").value,
    endDate: document.getElementById("endDate").value
  };
}

function fillForm(item) {
  document.getElementById("projectId").value = item.id;
  document.getElementById("name").value = item.name || "";
  document.getElementById("description").value = item.description || "";
  document.getElementById("status").value = item.status || "未开始";
  document.getElementById("level").value = item.level || "中";
  document.getElementById("startDate").value = item.startDate || "";
  document.getElementById("endDate").value = item.endDate || "";
  submitBtn.textContent = "保存修改";
}

function resetForm() {
  form.reset();
  document.getElementById("projectId").value = "";
  submitBtn.textContent = "新增项目";
  setMessage("");
}

function renderTable(list) {
  if (!list.length) {
    table.innerHTML = '<tr><td colspan="7" class="empty">暂无项目数据</td></tr>';
    return;
  }

  table.innerHTML = list.map(item => `
    <tr>
      <td>${item.id}</td>
      <td>${escapeHtml(item.name)}</td>
      <td>${escapeHtml(item.description || "-")}</td>
      <td><span class="badge status-${item.status}">${item.status}</span></td>
      <td>${item.level}</td>
      <td>${item.startDate || "-"} ~ ${item.endDate || "-"}</td>
      <td>
        <button type="button" class="secondary" onclick='editItem(${JSON.stringify(item)})'>编辑</button>
        <button type="button" class="danger" onclick='removeItem(${item.id})'>删除</button>
      </td>
    </tr>
  `).join("");
}

function escapeHtml(value) {
  return String(value)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;");
}

window.editItem = function(item) {
  fillForm(item);
  setMessage("已加载项目，可编辑后保存");
};

window.removeItem = async function(id) {
  if (!confirm("确认删除该项目吗？")) return;
  try {
    await request(`${API}/${id}`, { method: "DELETE" });
    setMessage("删除成功");
    await loadProjects();
  } catch (e) {
    setMessage(e.message, true);
  }
};

async function loadProjects() {
  try {
    const data = await request(API);
    renderTable(data.data || []);
  } catch (e) {
    setMessage(e.message, true);
  }
}

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  const id = document.getElementById("projectId").value;
  const payload = formData();
  if (!payload.name) {
    setMessage("项目名称不能为空", true);
    return;
  }
  try {
    if (id) {
      await request(`${API}/${id}`, {
        method: "PUT",
        body: JSON.stringify(payload)
      });
      setMessage("修改成功");
    } else {
      await request(API, {
        method: "POST",
        body: JSON.stringify(payload)
      });
      setMessage("新增成功");
    }
    resetForm();
    await loadProjects();
  } catch (err) {
    setMessage(err.message, true);
  }
});

loadProjects();
