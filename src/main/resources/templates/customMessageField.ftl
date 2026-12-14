<div class="form-cell cm-field" ${elementMetaData!}>
    <#if element.properties.showLabel! == "true">
    <label class="label">${element.properties.label!?html}</label>
    </#if>
    <#if builder && !messageHtml?has_content>
        <div style="padding:10px;border:1px dashed #cbd5e1;border-radius:8px;color:#64748b">Custom Message</div>
    </#if>
    <div class="cm-field-wrap" id="${elementParamName!}_cm">${messageHtml!}</div>
    ${assetsHtml!}
    <#if messageHtml?has_content && (condParam?has_content || watch?has_content)>
    <script type="text/javascript">
    (function(){
        var wrap = document.getElementById("${elementParamName!?js_string}_cm");
        if (!wrap) return;
        var box = wrap.querySelector(".cm-msg");
        var cond = { name: "${condParam?js_string}", op: "${condOperator?js_string}", value: "${condValue?js_string}" };
        var watch = {<#list watch?keys as k>"${k?js_string}":"${watch[k]?js_string}"<#if k?has_next>,</#if></#list>};
        var names = Object.keys(watch).map(function(k){ return watch[k]; });
        if (cond.name) names.push(cond.name);
        function val(name){
            var els = document.getElementsByName(name), out = [];
            for (var i = 0; i < els.length; i++) {
                var e = els[i];
                if ((e.type === "checkbox" || e.type === "radio") && !e.checked) continue;
                if (e.tagName === "SELECT" && e.multiple) {
                    for (var j = 0; j < e.options.length; j++) if (e.options[j].selected) out.push(e.options[j].value);
                } else { out.push(e.value); }
            }
            return out.join(";");
        }
        function lc(s){ return (s || "").toLowerCase(); }
        function test(op, a, e){
            a = (a || "").trim(); e = (e || "").trim();
            var parts = a.split(";").map(function(s){ return s.trim(); }).filter(function(s){ return s; });
            var list = e.split(",").map(function(s){ return s.trim(); }).filter(function(s){ return s; });
            function has(arr, v){ for (var i = 0; i < arr.length; i++) if (lc(arr[i]) === lc(v)) return true; return false; }
            function anyIn(){ for (var i = 0; i < parts.length; i++) if (has(list, parts[i])) return true; return false; }
            switch (op) {
                case "equals": return lc(a) === lc(e) || has(parts, e);
                case "notEquals": return !(lc(a) === lc(e) || has(parts, e));
                case "contains": return lc(a).indexOf(lc(e)) >= 0;
                case "notContains": return lc(a).indexOf(lc(e)) < 0;
                case "in": return anyIn();
                case "notIn": return !anyIn();
                case "empty": return a === "";
                case "notEmpty": return a !== "";
                case "greaterThan": case "lessThan":
                    var x = parseFloat(a.replace(/,/g, "")), y = parseFloat(e.replace(/,/g, ""));
                    if (isNaN(x) || isNaN(y)) return false;
                    return op === "greaterThan" ? x > y : x < y;
                default: return true;
            }
        }
        function refresh(){
            var spans = wrap.querySelectorAll("[data-cm-token]");
            for (var i = 0; i < spans.length; i++) {
                var n = watch[spans[i].getAttribute("data-cm-token")];
                if (n) spans[i].textContent = val(n);
            }
            if (cond.name && box && !box.getAttribute("data-cm-closed")) {
                var show = test(cond.op, val(cond.name), cond.value);
                box.style.display = show ? "" : "none";
                if (show && window.CustomMessage) { window.CustomMessage.stack(); }
            }
        }
        var timer = null;
        function schedule(e){ if (e.target && e.target.name && names.indexOf(e.target.name) >= 0) { clearTimeout(timer); timer = setTimeout(refresh, 150); } }
        document.addEventListener("input", schedule, true);
        document.addEventListener("change", schedule, true);
    })();
    </script>
    </#if>
</div>
