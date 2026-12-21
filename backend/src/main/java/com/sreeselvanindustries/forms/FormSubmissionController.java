package com.sreeselvanindustries.forms;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sreeselvanindustries.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

@RestController
@Tag(name = "MongoDB Form Viewer", description = "View stored Employee and Customer form submissions from MongoDB steal.form")
public class FormSubmissionController {

    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private final FormSubmissionMongoService formMongoService;
    private final ObjectMapper objectMapper;

    public FormSubmissionController(FormSubmissionMongoService formMongoService, ObjectMapper objectMapper) {
        this.formMongoService = formMongoService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/api/v1/forms")
    @Operation(summary = "List Employee and Customer form submissions stored in MongoDB (steal.form)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> listFormsJson(
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "100") int limit
    ) {
        List<FormSubmissionDocument> items = formMongoService.listRecent(category, limit);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("connectionUri", formMongoService.getMongoUri());
        payload.put("database", formMongoService.getDatabaseName());
        payload.put("collection", formMongoService.getCollectionName());
        payload.put("connected", formMongoService.isConnected());
        payload.put("totalCount", formMongoService.countAll());
        payload.put("employeeCount", formMongoService.countByCategory("EMPLOYEE"));
        payload.put("customerCount", formMongoService.countByCategory("CUSTOMER"));
        payload.put("items", items);
        return ResponseEntity.ok(ApiResponse.ok("MongoDB form submissions retrieved", payload));
    }

    @GetMapping(value = "/steal/form", produces = MediaType.TEXT_HTML_VALUE)
    @Operation(summary = "HTML viewer displaying all Employee and Customer form entries stored in MongoDB steal.form")
    public ResponseEntity<String> viewFormsHtml(
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "200") int limit
    ) {
        String normalizedCategory = category != null && !category.isBlank()
                ? category.trim().toUpperCase(Locale.ROOT)
                : "";
        List<FormSubmissionDocument> items = formMongoService.listRecent(normalizedCategory, limit);
        boolean connected = formMongoService.isConnected();
        long totalCount = formMongoService.countAll();
        long employeeCount = formMongoService.countByCategory("EMPLOYEE");
        long customerCount = formMongoService.countByCategory("CUSTOMER");

        StringBuilder rows = new StringBuilder();
        if (items.isEmpty()) {
            rows.append("""
                    <tr>
                      <td colspan="7" class="empty">
                        No form entries found in <code>steal.form</code> yet. Submit the Customer or Employee Login / Sign Up form in the web portal and refresh this page.
                      </td>
                    </tr>
                    """);
        } else {
            for (FormSubmissionDocument item : items) {
                String cat = safe(item.getCategory());
                String catBadgeClass = "EMPLOYEE".equalsIgnoreCase(cat) ? "badge-emp" : "badge-cust";
                String statusText = safe(item.getStatus());
                String statusBadgeClass = "SUCCESS".equalsIgnoreCase(statusText) ? "badge-ok" : "badge-fail";
                String timeText = item.getSubmittedAt() != null ? DISPLAY_TIME.format(item.getSubmittedAt()) : "-";
                String contact = buildContactSummary(item);
                String meta = buildRoleSummary(item);
                String dataJson = prettyJson(item.getFormData());

                rows.append("<tr>")
                        .append("<td class=\"mono\">").append(HtmlUtils.htmlEscape(timeText)).append("</td>")
                        .append("<td><span class=\"badge ").append(catBadgeClass).append("\">")
                        .append(HtmlUtils.htmlEscape(cat)).append("</span></td>")
                        .append("<td><strong>").append(HtmlUtils.htmlEscape(safe(item.getFormType()))).append("</strong>")
                        .append("<div class=\"sub\">").append(HtmlUtils.htmlEscape(safe(item.getSourceForm()))).append("</div></td>")
                        .append("<td><span class=\"badge ").append(statusBadgeClass).append("\">")
                        .append(HtmlUtils.htmlEscape(statusText)).append("</span>")
                        .append("<div class=\"sub\">").append(HtmlUtils.htmlEscape(safe(item.getAction()))).append("</div></td>")
                        .append("<td><strong>").append(HtmlUtils.htmlEscape(displayName(item))).append("</strong>")
                        .append("<div class=\"sub\">").append(HtmlUtils.htmlEscape(meta)).append("</div></td>")
                        .append("<td>").append(HtmlUtils.htmlEscape(contact)).append("</td>")
                        .append("<td><pre>").append(HtmlUtils.htmlEscape(dataJson)).append("</pre></td>")
                        .append("</tr>\n");
            }
        }

        String html = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>MongoDB Form Data | steal.form</title>
                  <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; margin: 0; background: #f8fafc; color: #0f172a; }
                    .container { max-width: 1280px; margin: 0 auto; padding: 24px; }
                    .header { background: #ffffff; border: 1px solid #e2e8f0; border-radius: 12px; padding: 20px 24px; margin-bottom: 18px; display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 16px; }
                    h1 { margin: 0 0 6px 0; font-size: 20px; }
                    .meta { font-size: 13px; color: #475569; }
                    .meta code { background: #f1f5f9; padding: 2px 6px; border-radius: 4px; color: #0f172a; }
                    .stats { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; }
                    .pill { padding: 6px 12px; border-radius: 999px; font-size: 12px; font-weight: 600; border: 1px solid #e2e8f0; background: #ffffff; }
                    .pill-ok { background: #f0fdf4; border-color: #bbf7d0; color: #15803d; }
                    .pill-down { background: #fef2f2; border-color: #fecaca; color: #b91c1c; }
                    .toolbar { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 16px; align-items: center; }
                    .btn { display: inline-block; padding: 8px 14px; border-radius: 8px; text-decoration: none; font-size: 13px; font-weight: 600; border: 1px solid #cbd5e1; background: #ffffff; color: #1e293b; cursor: pointer; }
                    .btn.active { background: #ff790e; border-color: #ff790e; color: #ffffff; }
                    .btn-blue { background: #eff6ff; border-color: #bfdbfe; color: #1d4ed8; }
                    .btn-live { background: #f0fdf4; border-color: #bbf7d0; color: #15803d; }
                    .live-note { margin-left: auto; font-size: 12px; color: #64748b; }
                    .card { background: #ffffff; border: 1px solid #e2e8f0; border-radius: 12px; overflow: hidden; }
                    table { width: 100%; border-collapse: collapse; font-size: 13px; }
                    th { text-align: left; background: #f1f5f9; padding: 12px 14px; font-size: 12px; text-transform: uppercase; letter-spacing: 0.04em; color: #475569; border-bottom: 1px solid #e2e8f0; }
                    td { padding: 12px 14px; border-bottom: 1px solid #f1f5f9; vertical-align: top; }
                    tr:hover td { background: #f8fafc; }
                    .mono { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 12px; white-space: nowrap; }
                    .sub { font-size: 11px; color: #64748b; margin-top: 3px; }
                    .badge { display: inline-block; padding: 3px 8px; border-radius: 999px; font-size: 11px; font-weight: 700; }
                    .badge-emp { background: #eff6ff; color: #1d4ed8; }
                    .badge-cust { background: #fff7ed; color: #c2410c; }
                    .badge-ok { background: #dcfce7; color: #15803d; }
                    .badge-fail { background: #fee2e2; color: #b91c1c; }
                    pre { margin: 0; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 11px; background: #f8fafc; border: 1px solid #e2e8f0; border-radius: 6px; padding: 8px; max-width: 440px; overflow-x: auto; white-space: pre-wrap; word-break: break-word; }
                    .empty { text-align: center; padding: 36px 20px; color: #64748b; }
                  </style>
                </head>
                <body>
                  <div class="container">
                    <div class="header">
                      <div>
                        <h1>Sree Selvan Industries — MongoDB Form Submissions</h1>
                        <div class="meta">
                          URI: <code>{{MONGO_URI}}</code> &bull; Database: <code>{{DATABASE_NAME}}</code> &bull; Collection: <code>{{COLLECTION_NAME}}</code>
                        </div>
                      </div>
                      <div class="stats">
                        <span id="connPill" class="pill {{CONN_CLASS}}">{{CONN_LABEL}}</span>
                        <span id="totalPill" class="pill">Total: {{TOTAL_COUNT}}</span>
                        <span id="empPill" class="pill">Employee: {{EMP_COUNT}}</span>
                        <span id="custPill" class="pill">Customer: {{CUST_COUNT}}</span>
                      </div>
                    </div>

                    <div class="toolbar">
                      <a class="btn {{ALL_ACTIVE}}" href="/steal/form">All Forms</a>
                      <a class="btn {{EMP_ACTIVE}}" href="/steal/form?category=EMPLOYEE">Employee Forms</a>
                      <a class="btn {{CUST_ACTIVE}}" href="/steal/form?category=CUSTOMER">Customer Forms</a>
                      <a class="btn btn-blue" href="/api/v1/forms{{QUERY_SUFFIX}}">JSON API</a>
                      <button class="btn" type="button" onclick="refreshForms(true)">Refresh Now</button>
                      <button id="liveBtn" class="btn btn-live" type="button" onclick="toggleAutoRefresh()">Live Refresh: ON (3s)</button>
                      <span id="lastSync" class="live-note">Auto-updating from MongoDB steal.form</span>
                    </div>

                    <div class="card">
                      <table>
                        <thead>
                          <tr>
                            <th>Submitted At</th>
                            <th>Category</th>
                            <th>Form Type</th>
                            <th>Status / Action</th>
                            <th>User / Code</th>
                            <th>Contact</th>
                            <th>Submitted Form Data</th>
                          </tr>
                        </thead>
                        <tbody id="formsBody">
                          {{ROWS}}
                        </tbody>
                      </table>
                    </div>
                  </div>
                  <script>
                    (function () {
                      let autoRefresh = true;
                      const bodyEl = document.getElementById('formsBody');
                      const connPill = document.getElementById('connPill');
                      const totalPill = document.getElementById('totalPill');
                      const empPill = document.getElementById('empPill');
                      const custPill = document.getElementById('custPill');
                      const liveBtn = document.getElementById('liveBtn');
                      const lastSync = document.getElementById('lastSync');

                      function safeText(val) {
                        return val !== null && val !== undefined && String(val).trim() !== '' ? String(val) : '-';
                      }

                      function formatTimestamp(iso) {
                        if (!iso) return '-';
                        const d = new Date(iso);
                        if (Number.isNaN(d.getTime())) return String(iso);
                        const pad = (n) => String(n).padStart(2, '0');
                        return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + ' '
                          + pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds());
                      }

                      function appendDiv(parent, cls, text) {
                        const div = document.createElement('div');
                        if (cls) div.className = cls;
                        div.textContent = text;
                        parent.appendChild(div);
                      }

                      function buildContact(item) {
                        const parts = [];
                        if (item.phone && String(item.phone).trim() !== '') parts.push(item.phone);
                        if (item.email && String(item.email).trim() !== '') parts.push(item.email);
                        if (parts.length === 0 && item.identifier) parts.push('Input: ' + item.identifier);
                        return parts.length > 0 ? parts.join(' | ') : '-';
                      }

                      function buildMeta(item) {
                        const parts = [];
                        if (item.employeeCode) parts.push(item.employeeCode);
                        if (item.customerCode) parts.push(item.customerCode);
                        if (item.designation) parts.push(item.designation);
                        if (Array.isArray(item.roles) && item.roles.length > 0) parts.push(item.roles.join(', '));
                        return parts.length > 0 ? parts.join(' | ') : '-';
                      }

                      function renderItems(items) {
                        bodyEl.replaceChildren();
                        if (!Array.isArray(items) || items.length === 0) {
                          const tr = document.createElement('tr');
                          const td = document.createElement('td');
                          td.colSpan = 7;
                          td.className = 'empty';
                          td.textContent = 'No form entries found in steal.form yet. Submit the Customer or Employee Login / Sign Up form in the web portal and it will appear here live.';
                          tr.appendChild(td);
                          bodyEl.appendChild(tr);
                          return;
                        }

                        items.forEach((item) => {
                          const tr = document.createElement('tr');

                          const tdTime = document.createElement('td');
                          tdTime.className = 'mono';
                          tdTime.textContent = formatTimestamp(item.submittedAt);
                          tr.appendChild(tdTime);

                          const tdCat = document.createElement('td');
                          const cat = safeText(item.category);
                          const catBadge = document.createElement('span');
                          catBadge.className = 'badge ' + (cat.toUpperCase() === 'EMPLOYEE' ? 'badge-emp' : 'badge-cust');
                          catBadge.textContent = cat;
                          tdCat.appendChild(catBadge);
                          tr.appendChild(tdCat);

                          const tdForm = document.createElement('td');
                          const formStrong = document.createElement('strong');
                          formStrong.textContent = safeText(item.formType);
                          tdForm.appendChild(formStrong);
                          appendDiv(tdForm, 'sub', safeText(item.sourceForm));
                          tr.appendChild(tdForm);

                          const tdStatus = document.createElement('td');
                          const statusText = safeText(item.status);
                          const statusBadge = document.createElement('span');
                          statusBadge.className = 'badge ' + (statusText.toUpperCase() === 'SUCCESS' ? 'badge-ok' : 'badge-fail');
                          statusBadge.textContent = statusText;
                          tdStatus.appendChild(statusBadge);
                          appendDiv(tdStatus, 'sub', safeText(item.action));
                          tr.appendChild(tdStatus);

                          const tdUser = document.createElement('td');
                          const userStrong = document.createElement('strong');
                          userStrong.textContent = item.fullName && String(item.fullName).trim() !== ''
                            ? item.fullName
                            : safeText(item.identifier);
                          tdUser.appendChild(userStrong);
                          appendDiv(tdUser, 'sub', buildMeta(item));
                          tr.appendChild(tdUser);

                          const tdContact = document.createElement('td');
                          tdContact.textContent = buildContact(item);
                          tr.appendChild(tdContact);

                          const tdJson = document.createElement('td');
                          const pre = document.createElement('pre');
                          pre.textContent = JSON.stringify(item.formData || {}, null, 2);
                          tdJson.appendChild(pre);
                          tr.appendChild(tdJson);

                          bodyEl.appendChild(tr);
                        });
                      }

                      window.refreshForms = async function (manual) {
                        try {
                          const cat = new URLSearchParams(window.location.search).get('category') || '';
                          const apiUrl = '/api/v1/forms' + (cat ? '?category=' + encodeURIComponent(cat) : '');
                          const res = await fetch(apiUrl, { cache: 'no-store' });
                          if (!res.ok) return;
                          const json = await res.json();
                          const data = json && json.data ? json.data : null;
                          if (!data) return;

                          connPill.className = 'pill ' + (data.connected ? 'pill-ok' : 'pill-down');
                          connPill.textContent = data.connected ? 'MongoDB CONNECTED' : 'MongoDB DISCONNECTED';
                          totalPill.textContent = 'Total: ' + (data.totalCount ?? 0);
                          empPill.textContent = 'Employee: ' + (data.employeeCount ?? 0);
                          custPill.textContent = 'Customer: ' + (data.customerCount ?? 0);
                          renderItems(data.items || []);
                          lastSync.textContent = (manual ? 'Refreshed at ' : 'Live synced at ') + new Date().toLocaleTimeString();
                        } catch (_) {
                          lastSync.textContent = 'Waiting for backend connection...';
                        }
                      };

                      window.toggleAutoRefresh = function () {
                        autoRefresh = !autoRefresh;
                        liveBtn.className = autoRefresh ? 'btn btn-live' : 'btn';
                        liveBtn.textContent = autoRefresh ? 'Live Refresh: ON (3s)' : 'Live Refresh: OFF';
                      };

                      setInterval(() => {
                        if (autoRefresh) {
                          window.refreshForms(false);
                        }
                      }, 3000);
                    })();
                  </script>
                </body>
                </html>
                """
                .replace("{{MONGO_URI}}", HtmlUtils.htmlEscape(formMongoService.getMongoUri()))
                .replace("{{DATABASE_NAME}}", HtmlUtils.htmlEscape(formMongoService.getDatabaseName()))
                .replace("{{COLLECTION_NAME}}", HtmlUtils.htmlEscape(formMongoService.getCollectionName()))
                .replace("{{CONN_CLASS}}", connected ? "pill-ok" : "pill-down")
                .replace("{{CONN_LABEL}}", connected ? "MongoDB CONNECTED" : "MongoDB DISCONNECTED")
                .replace("{{TOTAL_COUNT}}", String.valueOf(totalCount))
                .replace("{{EMP_COUNT}}", String.valueOf(employeeCount))
                .replace("{{CUST_COUNT}}", String.valueOf(customerCount))
                .replace("{{ALL_ACTIVE}}", normalizedCategory.isEmpty() ? "active" : "")
                .replace("{{EMP_ACTIVE}}", "EMPLOYEE".equals(normalizedCategory) ? "active" : "")
                .replace("{{CUST_ACTIVE}}", "CUSTOMER".equals(normalizedCategory) ? "active" : "")
                .replace("{{QUERY_SUFFIX}}", normalizedCategory.isEmpty() ? "" : "?category=" + HtmlUtils.htmlEscape(normalizedCategory))
                .replace("{{ROWS}}", rows.toString());

        return ResponseEntity.ok().contentType(MediaType.TEXT_HTML).body(html);
    }

    private String prettyJson(Map<String, Object> data) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(data != null ? data : Map.of());
        } catch (JsonProcessingException ex) {
            return String.valueOf(data);
        }
    }

    private static String displayName(FormSubmissionDocument item) {
        if (item.getFullName() != null && !item.getFullName().isBlank()) {
            return item.getFullName();
        }
        if (item.getIdentifier() != null && !item.getIdentifier().isBlank()) {
            return item.getIdentifier();
        }
        return "-";
    }

    private static String buildRoleSummary(FormSubmissionDocument item) {
        StringBuilder sb = new StringBuilder();
        if (item.getEmployeeCode() != null) sb.append(item.getEmployeeCode());
        if (item.getCustomerCode() != null) {
            if (!sb.isEmpty()) sb.append(" | ");
            sb.append(item.getCustomerCode());
        }
        if (item.getDesignation() != null) {
            if (!sb.isEmpty()) sb.append(" | ");
            sb.append(item.getDesignation());
        }
        if (item.getRoles() != null && !item.getRoles().isEmpty()) {
            if (!sb.isEmpty()) sb.append(" | ");
            sb.append(String.join(", ", item.getRoles()));
        }
        return sb.isEmpty() ? "-" : sb.toString();
    }

    private static String buildContactSummary(FormSubmissionDocument item) {
        StringBuilder sb = new StringBuilder();
        if (item.getPhone() != null && !item.getPhone().isBlank()) sb.append(item.getPhone());
        if (item.getEmail() != null && !item.getEmail().isBlank()) {
            if (!sb.isEmpty()) sb.append(" | ");
            sb.append(item.getEmail());
        }
        if (sb.isEmpty() && item.getIdentifier() != null) {
            sb.append("Input: ").append(item.getIdentifier());
        }
        return sb.isEmpty() ? "-" : sb.toString();
    }

    private static String safe(String val) {
        return val != null && !val.isBlank() ? val : "-";
    }
}
