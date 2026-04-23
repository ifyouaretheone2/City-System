const API = "/api/projects";
const table = document.getElementById("projectTable");
const form = document.getElementById("projectForm");
const msg = document.getElementById("message");
const submitBtn = document.getElementById("submitBtn");

let currentPage = 1;
let currentPageSize = 10;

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

function getFilterParams() {
  return {
    keyword: document.getElementById("filterKeyword")?.value?.trim() || "",
    status: document.getElementById("filterStatus")?.value || "",
    level: document.getElementById("filterLevel")?.value || "",
    startDateFrom: document.getElementById("filterStartDateFrom")?.value || "",
    startDateTo: document.getElementById("filterStartDateTo")?.value || "",
    sortBy: document.getElementById("sortBy")?.value || "id",
    sortDir: document.getElementById("sortDir")?.value || "asc"
  };
}

function buildQueryString(params) {
  const parts = [];
  if (params.keyword) parts.push(`keyword=${encodeURIComponent(params.keyword)}`);
  if (params.status) parts.push(`status=${encodeURIComponent(params.status)}`);
  if (params.level) parts.push(`level=${encodeURIComponent(params.level)}`);
  if (params.startDateFrom) parts.push(`startDateFrom=${params.startDateFrom}`);
  if (params.startDateTo) parts.push(`startDateTo=${params.startDateTo}`);
  if (params.sortBy) parts.push(`sortBy=${params.sortBy}`);
  if (params.sortDir) parts.push(`sortDir=${params.sortDir}`);
  if (params.page > 1) parts.push(`page=${params.page}`);
  if (params.pageSize && params.pageSize !== 10) parts.push(`pageSize=${params.pageSize}`);
  return parts.length > 0 ? "?" + parts.join("&") : "";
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

function renderPagination(result) {
  const infoEl = document.getElementById("paginationInfo");
  const buttonsEl = document.getElementById("paginationButtons");
  const pageSizeEl = document.getElementById("pageSize");

  if (pageSizeEl) {
    pageSizeEl.value = result.pageSize || 10;
  }

  if (!result.total || result.total <= 0) {
    if (infoEl) infoEl.textContent = "共 0 条";
    if (buttonsEl) buttonsEl.innerHTML = "";
    return;
  }

  const { total, page, totalPages, pageSize } = result;
  const start = (page - 1) * pageSize + 1;
  const end = Math.min(page * pageSize, total);

  if (infoEl) {
    infoEl.textContent = `共 ${total} 条，第 ${start}-${end} 条`;
  }

  if (buttonsEl) {
    let buttonsHtml = "";

    buttonsHtml += `<button class="page-btn ${page <= 1 ? 'disabled' : ''}" 
      onclick="${page > 1 ? `goToPage(${page - 1})` : 'return false'}"
      ${page <= 1 ? 'disabled' : ''}>上一页</button>`;

    const maxVisible = 5;
    let startPage = Math.max(1, page - Math.floor(maxVisible / 2));
    let endPage = Math.min(totalPages, startPage + maxVisible - 1);
    
    if (endPage - startPage + 1 < maxVisible) {
      startPage = Math.max(1, endPage - maxVisible + 1);
    }

    if (startPage > 1) {
      buttonsHtml += `<button class="page-btn" onclick="goToPage(1)">1</button>`;
      if (startPage > 2) {
        buttonsHtml += `<span class="page-ellipsis">...</span>`;
      }
    }

    for (let i = startPage; i <= endPage; i++) {
      buttonsHtml += `<button class="page-btn ${i === page ? 'active' : ''}" 
        onclick="goToPage(${i})">${i}</button>`;
    }

    if (endPage < totalPages) {
      if (endPage < totalPages - 1) {
        buttonsHtml += `<span class="page-ellipsis">...</span>`;
      }
      buttonsHtml += `<button class="page-btn" onclick="goToPage(${totalPages})">${totalPages}</button>`;
    }

    buttonsHtml += `<button class="page-btn ${page >= totalPages ? 'disabled' : ''}" 
      onclick="${page < totalPages ? `goToPage(${page + 1})` : 'return false'}"
      ${page >= totalPages ? 'disabled' : ''}>下一页</button>`;

    buttonsEl.innerHTML = buttonsHtml;
  }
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

window.applyFilter = function() {
  currentPage = 1;
  loadProjects();
};

window.resetFilter = function() {
  document.getElementById("filterKeyword").value = "";
  document.getElementById("filterStatus").value = "";
  document.getElementById("filterLevel").value = "";
  document.getElementById("filterStartDateFrom").value = "";
  document.getElementById("filterStartDateTo").value = "";
  document.getElementById("sortBy").value = "id";
  document.getElementById("sortDir").value = "asc";
  currentPage = 1;
  loadProjects();
};

window.goToPage = function(page) {
  currentPage = page;
  loadProjects();
};

window.changePageSize = function() {
  const pageSizeEl = document.getElementById("pageSize");
  if (pageSizeEl) {
    currentPageSize = parseInt(pageSizeEl.value) || 10;
    currentPage = 1;
    loadProjects();
  }
};

async function loadProjects() {
  try {
    const filterParams = getFilterParams();
    const queryParams = {
      ...filterParams,
      page: currentPage,
      pageSize: currentPageSize
    };
    const queryString = buildQueryString(queryParams);
    const data = await request(API + queryString);
    
    if (data.page !== undefined) {
      currentPage = data.page;
    }
    
    renderTable(data.data || []);
    renderPagination({
      total: data.total || 0,
      page: data.page || 1,
      totalPages: data.totalPages || 1,
      pageSize: data.pageSize || currentPageSize
    });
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
    currentPage = 1;
    await loadProjects();
  } catch (err) {
    setMessage(err.message, true);
  }
});

loadProjects();
