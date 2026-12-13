// ===== Tab switching =====
document.querySelectorAll(".tab-btn").forEach(btn => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".tab-btn").forEach(b => b.classList.remove("active"));
    document.querySelectorAll(".tab-panel").forEach(p => p.classList.remove("active"));
    btn.classList.add("active");
    document.getElementById(btn.dataset.tab).classList.add("active");
  });
});

// ===== Helpers =====
async function postForm(url, data) {
  const body = new URLSearchParams(data).toString();
  const res = await fetch(url, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body
  });
  return res.json();
}

async function getJson(url) {
  const res = await fetch(url);
  return res.json();
}

function formToObject(form) {
  const data = {};
  new FormData(form).forEach((v, k) => data[k] = v);
  return data;
}

// ===== MEMBERS =====
async function loadMembers() {
  const members = await getJson("/api/members");
  const tbody = document.querySelector("#membersTable tbody");
  tbody.innerHTML = "";
  members.forEach(m => {
    const tr = document.createElement("tr");
    tr.innerHTML = `<td>${m.id}</td><td>${m.name}</td><td>${m.contact}</td><td>${m.membershipType}</td>
      <td>${m.assignedTrainerId ?? "None"}</td>
      <td><button data-id="${m.id}" class="del-member">Remove</button></td>`;
    tbody.appendChild(tr);
  });
  document.querySelectorAll(".del-member").forEach(b => {
    b.addEventListener("click", async () => {
      await postForm("/api/members/delete", { id: b.dataset.id });
      loadMembers();
    });
  });
}

document.getElementById("memberForm").addEventListener("submit", async e => {
  e.preventDefault();
  await postForm("/api/members", formToObject(e.target));
  e.target.reset();
  loadMembers();
});

document.getElementById("memberListAllBtn").addEventListener("click", loadMembers);

document.getElementById("memberSearchBtn").addEventListener("click", async () => {
  const q = document.getElementById("memberSearchInput").value;
  const members = await getJson("/api/members/search?q=" + encodeURIComponent(q));
  const tbody = document.querySelector("#membersTable tbody");
  tbody.innerHTML = "";
  members.forEach(m => {
    const tr = document.createElement("tr");
    tr.innerHTML = `<td>${m.id}</td><td>${m.name}</td><td>${m.contact}</td><td>${m.membershipType}</td>
      <td>${m.assignedTrainerId ?? "None"}</td><td></td>`;
    tbody.appendChild(tr);
  });
});

// ===== TRAINERS =====
async function loadTrainers() {
  const trainers = await getJson("/api/trainers");
  const tbody = document.querySelector("#trainersTable tbody");
  tbody.innerHTML = "";
  trainers.forEach(t => {
    const tr = document.createElement("tr");
    tr.innerHTML = `<td>${t.id}</td><td>${t.name}</td><td>${t.specialization}</td><td>${t.assignedMemberCount}</td>`;
    tbody.appendChild(tr);
  });
}

document.getElementById("trainerForm").addEventListener("submit", async e => {
  e.preventDefault();
  await postForm("/api/trainers", formToObject(e.target));
  e.target.reset();
  loadTrainers();
});

document.getElementById("assignBtn").addEventListener("click", async () => {
  const memberId = document.getElementById("assignMemberId").value;
  const result = await postForm("/api/trainers/assign", { memberId });
  document.getElementById("assignResult").textContent = result.error
    ? "Error: " + result.error
    : `Assigned trainer (round-robin): ${result.name}`;
  loadTrainers();
  loadMembers();
});

// ===== CLASSES =====
async function loadClasses() {
  const classes = await getJson("/api/classes");
  const tbody = document.querySelector("#classesTable tbody");
  tbody.innerHTML = "";
  classes.forEach(c => {
    const tr = document.createElement("tr");
    tr.innerHTML = `<td>${c.id}</td><td>${c.name}</td><td>${c.trainerId}</td>
      <td>${String(c.startHour).padStart(2,"0")}:00-${String(c.endHour).padStart(2,"0")}:00</td>
      <td>${c.attendeeIds.length}/${c.capacity}</td>`;
    tbody.appendChild(tr);
  });
}

document.getElementById("classForm").addEventListener("submit", async e => {
  e.preventDefault();
  const result = await postForm("/api/classes", formToObject(e.target));
  document.getElementById("classResult").textContent = result.conflicts && result.conflicts.length
    ? "Scheduled, but conflicts with: " + result.conflicts.join(", ")
    : "Class scheduled, no conflicts.";
  e.target.reset();
  loadClasses();
});

document.getElementById("enrollBtn").addEventListener("click", async () => {
  const classId = document.getElementById("enrollClassId").value;
  const memberId = document.getElementById("enrollMemberId").value;
  const result = await postForm("/api/classes/enroll", { classId, memberId });
  document.getElementById("enrollResult").textContent = result.message;
  loadClasses();
});

document.getElementById("checkinBtn").addEventListener("click", async () => {
  const memberId = document.getElementById("checkinMemberId").value;
  const classId = document.getElementById("checkinClassId").value;
  await postForm("/api/classes/checkin", { memberId, classId });
  alert("Checked in.");
});

document.getElementById("conflictBtn").addEventListener("click", async () => {
  const classId = document.getElementById("conflictClassId").value;
  const cluster = await getJson("/api/classes/conflicts?classId=" + encodeURIComponent(classId));
  document.getElementById("conflictResult").textContent = cluster.length
    ? "Conflict cluster: " + cluster.join(", ")
    : "No conflicts.";
});

// ===== EQUIPMENT =====
async function loadEquipment() {
  const items = await getJson("/api/equipment");
  const tbody = document.querySelector("#equipmentTable tbody");
  tbody.innerHTML = "";
  items.forEach(e => {
    const tr = document.createElement("tr");
    tr.innerHTML = `<td>${e.id}</td><td>${e.name}</td><td>${e.quantity}</td><td>${e.status}</td>
      <td><button data-id="${e.id}" class="del-equip">Remove</button></td>`;
    tbody.appendChild(tr);
  });
  document.querySelectorAll(".del-equip").forEach(b => {
    b.addEventListener("click", async () => {
      await postForm("/api/equipment/delete", { id: b.dataset.id });
      loadEquipment();
    });
  });
}

document.getElementById("equipmentForm").addEventListener("submit", async e => {
  e.preventDefault();
  await postForm("/api/equipment", formToObject(e.target));
  e.target.reset();
  loadEquipment();
});

// ===== BILLING =====
document.getElementById("payForm").addEventListener("submit", async e => {
  e.preventDefault();
  await postForm("/api/billing/pay", formToObject(e.target));
  e.target.reset();
});

document.getElementById("historyBtn").addEventListener("click", async () => {
  const memberId = document.getElementById("historyMemberId").value;
  const history = await getJson("/api/billing/history?memberId=" + encodeURIComponent(memberId));
  const list = document.getElementById("historyList");
  list.innerHTML = "";
  if (history.length === 0) {
    list.innerHTML = "<li>No payments yet.</li>";
  } else {
    history.forEach(t => {
      const li = document.createElement("li");
      li.textContent = `[${t.timestamp}] ${t.memberId} paid Rs.${t.amount.toFixed(2)} - ${t.description}`;
      list.appendChild(li);
    });
  }
});

document.getElementById("undoBtn").addEventListener("click", async () => {
  const memberId = document.getElementById("historyMemberId").value;
  const result = await postForm("/api/billing/undo", { memberId });
  alert(result.undone ? "Undid: " + result.undone.description : "No payment to undo.");
  document.getElementById("historyBtn").click();
});

// ===== TREES & GRAPH (Phase 2) =====
document.getElementById("bstSearchBtn").addEventListener("click", async () => {
  const id = document.getElementById("bstSearchId").value;
  const result = await getJson("/api/trees/bst-search?id=" + encodeURIComponent(id));
  document.getElementById("bstResult").textContent = result.found === false
    ? "Not found."
    : `ID:${result.id}  Name:${result.name}  Contact:${result.contact}  Plan:${result.membershipType}  Trainer:${result.assignedTrainerId ?? "None"}`;
});
document.getElementById("bstSortedBtn").addEventListener("click", async () => {
  const sorted = await getJson("/api/trees/bst-sorted");
  document.getElementById("bstResult").textContent = sorted.length === 0
    ? "No members yet."
    : "Sorted by ID (BST in-order traversal):\n" + sorted.map(m => `  ${m.id} - ${m.name} (${m.membershipType})`).join("\n");
});
document.getElementById("bstHeightBtn").addEventListener("click", async () => {
  const h = await getJson("/api/trees/bst-height");
  document.getElementById("bstResult").textContent =
    `BST height: ${h.height}\nIdeal balanced height for ${h.nodeCount} members: ${h.idealHeight}\n` +
    (h.height > h.idealHeight ? "(This BST is NOT perfectly balanced - that's expected, it has no self-balancing logic.)" : "(Currently balanced.)");
});

document.getElementById("avlSearchBtn").addEventListener("click", async () => {
  const id = document.getElementById("avlSearchId").value;
  const result = await getJson("/api/trees/avl-search?id=" + encodeURIComponent(id));
  document.getElementById("avlResult").textContent = result.found === false
    ? "Not found."
    : `ID:${result.id}  Name:${result.name}  Qty:${result.quantity}  Status:${result.status}`;
});
document.getElementById("avlSortedBtn").addEventListener("click", async () => {
  const sorted = await getJson("/api/trees/avl-sorted");
  document.getElementById("avlResult").textContent = sorted.length === 0
    ? "No equipment yet."
    : "Sorted by ID (AVL in-order traversal):\n" + sorted.map(e => `  ${e.id} - ${e.name} (qty ${e.quantity})`).join("\n");
});
document.getElementById("avlHeightBtn").addEventListener("click", async () => {
  const h = await getJson("/api/trees/avl-height");
  document.getElementById("avlResult").textContent =
    `AVL height: ${h.height}\nIdeal balanced height for ${h.nodeCount} items: ${h.idealHeight}\n(AVL always stays this close to ideal - guaranteed by rotations.)`;
});

document.getElementById("dfsBtn").addEventListener("click", async () => {
  const classId = document.getElementById("dfsClassId").value;
  const result = await getJson("/api/trees/dfs?classId=" + encodeURIComponent(classId));
  document.getElementById("dfsResult").textContent =
    `BFS order: ${result.bfs.length ? result.bfs.join(" -> ") : "(no conflicts)"}`;
});

// ===== SORTING & SEARCHING (Phase 3) =====
function showMember(m) {
  return `ID:${m.id}  Name:${m.name}  Contact:${m.contact}  Plan:${m.membershipType}  Trainer:${m.assignedTrainerId ?? "None"}`;
}

document.getElementById("mergeSortBtn").addEventListener("click", async () => {
  const list = await getJson("/api/sort/members-merge");
  document.getElementById("mergeResult").textContent = list.length === 0
    ? "No members yet."
    : "Merge Sort (stable, O(n log n) always):\n" + list.map((m, i) => `  ${i + 1}. ${m.name} (${m.id}, ${m.membershipType})`).join("\n");
});

document.getElementById("linearSearchBtn").addEventListener("click", async () => {
  const contact = document.getElementById("linearContact").value;
  const m = await getJson("/api/search/member-linear?contact=" + encodeURIComponent(contact));
  document.getElementById("linearResult").textContent = m.found === false
    ? "Not found. (Linear search checked every member - O(n).)"
    : "Found via Linear Search (checks one by one, O(n)):\n  " + showMember(m);
});

document.getElementById("binarySearchBtn").addEventListener("click", async () => {
  const id = document.getElementById("binaryId").value;
  const m = await getJson("/api/search/member-binary?id=" + encodeURIComponent(id));
  document.getElementById("binaryResult").textContent = m.found === false
    ? "Not found. (Binary search halved the sorted list each step - O(log n).)"
    : "Found via Binary Search (halves a sorted list each step, O(log n)):\n  " + showMember(m);
});

// ===== ROUTES & PLANNING (Unit 4) and OPTIMIZATION (Unit 5) =====
let layout = null;

function buildTable(containerId, headers, rows, cellClass) {
  const container = document.getElementById(containerId);
  container.innerHTML = "";
  const table = document.createElement("table");
  table.className = "matrix";
  const thead = document.createElement("thead");
  const hr = document.createElement("tr");
  headers.forEach(h => { const th = document.createElement("th"); th.textContent = h; hr.appendChild(th); });
  thead.appendChild(hr);
  table.appendChild(thead);
  const tbody = document.createElement("tbody");
  rows.forEach((row, r) => {
    const tr = document.createElement("tr");
    row.forEach((cell, c) => {
      const td = document.createElement("td");
      td.textContent = cell;
      const cls = [];
      if (c === 0) cls.push("rowhead");
      if (cellClass) { const extra = cellClass(cell, r, c); if (extra) cls.push(extra); }
      td.className = cls.join(" ");
      tr.appendChild(td);
    });
    tbody.appendChild(tr);
  });
  table.appendChild(tbody);
  container.appendChild(table);
}

function fillSelect(selectId, labels, selectedIndex) {
  const sel = document.getElementById(selectId);
  sel.innerHTML = "";
  labels.forEach((label, i) => {
    const opt = document.createElement("option");
    opt.value = i;
    opt.textContent = label;
    if (i === selectedIndex) opt.selected = true;
    sel.appendChild(opt);
  });
}

function closedParam() {
  return Array.from(document.querySelectorAll("#closedZones input:checked")).map(c => c.value).join(",");
}

async function loadLayout() {
  layout = await getJson("/api/layout/zones");

  fillSelect("dijkstraFrom", layout.zones, 0);
  fillSelect("dijkstraTo", layout.zones, 5);

  const closedBox = document.getElementById("closedZones");
  closedBox.innerHTML = "";
  layout.zones.forEach((name, i) => {
    const label = document.createElement("label");
    const cb = document.createElement("input");
    cb.type = "checkbox";
    cb.value = i;
    label.appendChild(cb);
    label.appendChild(document.createTextNode(name));
    closedBox.appendChild(label);
  });

  buildTable("corridorTable", ["Zone A", "Zone B", "Corridor length"],
    layout.edges.map(e => [e.a, e.b, e.weight + " m"]));

  const wish = await getJson("/api/plan/wishlist");
  buildTable("wishlistTable", ["Wishlist item", "Cost (Rs. thousand)", "Value score"],
    wish.items.map(i => [i.name, i.cost, i.value]));
}

document.getElementById("dijkstraBtn").addEventListener("click", async () => {
  const from = document.getElementById("dijkstraFrom").value;
  const to = document.getElementById("dijkstraTo").value;
  const r = await getJson(`/api/layout/dijkstra?from=${from}&to=${to}&closed=${closedParam()}`);
  const out = document.getElementById("dijkstraResult");
  if (r.error) out.textContent = "Error: " + r.error;
  else if (!r.reachable) out.textContent = `No route from ${r.from} to ${r.to}.\n${r.note}`;
  else out.textContent = `Shortest route (Dijkstra):\n  ${r.path.join(" -> ")}\nTotal walking distance: ${r.distance} m`;
});

document.getElementById("knapsackBtn").addEventListener("click", async () => {
  const budget = document.getElementById("knapsackBudget").value;
  const r = await getJson("/api/plan/knapsack?budget=" + encodeURIComponent(budget));
  const out = document.getElementById("knapsackResult");
  if (r.error) { out.textContent = "Error: " + r.error; return; }
  out.textContent = r.chosen.length === 0 ? `Budget Rs.${r.budget}k is too small to buy anything on the wishlist.`
    : `Best purchase within Rs.${r.budget} thousand:\n` + r.chosen.map(i => `  ${i.name} (cost ${i.cost}, value ${i.value})`).join("\n")
      + `\nTotal cost: Rs.${r.totalCost}k   Total value score: ${r.totalValue}`;
});

document.getElementById("queensBtn").addEventListener("click", async () => {
  const n = document.getElementById("queensN").value;
  const r = await getJson("/api/solve/nqueens?n=" + encodeURIComponent(n));
  const out = document.getElementById("queensResult");
  if (r.error) { out.textContent = "Error: " + r.error; return; }
  out.textContent = r.solutionCount === 0 ? `No way to place ${r.n} supervisors without them seeing each other.`
    : `${r.n} supervisors can be placed in ${r.solutionCount} different ways. One of them:\n\n` +
      r.board.map(row => "  " + row.split("").join(" ")).join("\n");
});

document.getElementById("subsetBtn").addEventListener("click", async () => {
  const target = document.getElementById("subsetTarget").value;
  const r = await getJson("/api/solve/subsetsum?target=" + encodeURIComponent(target));
  const out = document.getElementById("subsetResult");
  if (r.error) { out.textContent = "Error: " + r.error; return; }
  out.textContent = !r.found ? `No combination of wishlist items costs exactly Rs.${r.target} thousand.`
    : `Items costing exactly Rs.${r.target} thousand:\n` + r.items.map(i => `  ${i.name} (${i.cost})`).join("\n")
      + `\n(${r.solutionCount} different combination(s) work.)`;
});

// ===== Initial load =====
loadMembers(); loadTrainers(); loadClasses(); loadEquipment();
loadLayout().catch(err => console.error("Could not load the gym layout:", err));