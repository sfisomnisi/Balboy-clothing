<% String pageTitle = "Footer Pages"; %>
<%@ include file="/WEB-INF/jspf/admin_header.jspf" %>
<%
    SiteDAO sdao = new SiteDAO();
    List<SiteDAO.Page> all = sdao.pages();
    String slug = request.getParameter("slug");
    SiteDAO.Page cur = slug == null ? null : sdao.page(slug);
    boolean creating = cur == null;
    if (cur == null) { cur = new SiteDAO.Page(); cur.group = "Policies"; cur.content = ""; }
%>
<h1>Footer pages</h1>
<p class="muted">Each page appears as a link in the store footer and opens its own page. Edit the text below, or add a new page.</p>
<div class="fp-layout">
    <div class="panel">
        <% for (String g : Util.GROUPS) { %><h3><%= g %></h3><ul class="fp-list">
            <% for (SiteDAO.Page p : all) if (p.group.equals(g)) { %><li><a href="?slug=<%= Util.h(p.slug) %>" class="<%= p.slug.equals(slug) ? "on" : "" %>"><%= Util.h(p.title) %></a></li><% } %>
        </ul><% } %>
        <p><a class="btn btn-sm" href="footer_pages.jsp">+ New page</a></p>
    </div>
    <form class="panel" method="POST" action="<%= ctx %>/admin/do/footer-save" onsubmit="document.getElementById('content').value=document.getElementById('editor').innerHTML">
        <h3><%= creating ? "New page" : "Editing: " + Util.h(cur.title) %></h3>
        <input type="hidden" name="oldSlug" value="<%= creating ? "" : Util.h(cur.slug) %>">
        <div class="two"><div><label>Title (link text)</label><input name="title" required maxlength="100" value="<%= Util.h(cur.title) %>"></div>
        <div><label>Footer column</label><select name="group"><% for (String g : Util.GROUPS) { %><option <%= g.equals(cur.group) ? "selected" : "" %>><%= g %></option><% } %></select></div></div>
        <label>Order in column</label><input type="number" name="sort" value="<%= cur.sortNo %>" style="width:100px">
        <label>Page text</label>
        <div class="toolbar">
            <button type="button" onclick="fmt('bold')"><b>B</b></button><button type="button" onclick="fmt('italic')"><i>I</i></button>
            <button type="button" onclick="fmt('formatBlock','H3')">Heading</button><button type="button" onclick="fmt('formatBlock','P')">Paragraph</button>
            <button type="button" onclick="fmt('insertUnorderedList')">&bull; List</button>
            <button type="button" onclick="var u=prompt('Link URL');if(u)fmt('createLink',u)">Link</button>
        </div>
        <div id="editor" class="editor" contenteditable="true"><%= cur.content %></div>
        <input type="hidden" name="content" id="content">
        <p><button class="btn">Save page</button>
    </form>
</div>
<% if (!creating) { %>
<form method="POST" action="<%= ctx %>/admin/do/footer-delete" onsubmit="return confirm('Delete this page and its footer link?')">
    <input type="hidden" name="slug" value="<%= Util.h(cur.slug) %>"><button class="btn btn-danger btn-sm">Delete this page</button></form>
<% } %>
<script>function fmt(c,v){document.getElementById('editor').focus();document.execCommand(c,false,v||null);}</script>
<%@ include file="/WEB-INF/jspf/admin_footer.jspf" %>
