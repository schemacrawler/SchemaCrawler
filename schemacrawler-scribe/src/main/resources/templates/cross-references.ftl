<#import "common.ftl" as common>
---
${frontMatter.reportFrontMatter("Cross-references", "Cross-references between database objects")}<#rt>
---

# ${msg.sectionCrossReferences()}

<#if crossReferenceEntries?has_content>
<@common.markdownTableHeader headers=[msg.headerName(), msg.headerType(), msg.labelReferencedBy(), msg.headerType()] />
<#list crossReferenceEntries as entry>
<#assign databaseObjectType = (entry.databaseObjectType!"unknown")?string>
<#assign usedByType = (entry.usedByDatabaseObjectType!"unknown")?string>
<#assign databaseObjectRef>
<#if databaseObjectType == "table" || databaseObjectType == "view">
<@common.tableLink table=entry.databaseObject/>
<#elseif databaseObjectType == "procedure" || databaseObjectType == "function" || databaseObjectType == "routine">
<@common.routineLink routine=entry.databaseObject/>
<#else>
${entry.databaseObject.fullName}
</#if>
</#assign>
<#assign usedByRef>
<#if usedByType == "table" || usedByType == "view">
<@common.tableLink table=entry.usedByDatabaseObject/>
<#elseif usedByType == "procedure" || usedByType == "function" || usedByType == "routine">
<@common.routineLink routine=entry.usedByDatabaseObject/>
<#else>
${entry.usedByDatabaseObject.fullName}
</#if>
</#assign>
<@common.markdownTableRow values=[databaseObjectRef, databaseObjectType, usedByRef, usedByType] />
</#list>
<#else>
_${msg.valueNa()}_
</#if>
