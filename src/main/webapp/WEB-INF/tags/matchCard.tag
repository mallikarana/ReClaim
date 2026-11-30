<%@ tag body-content="empty" pageEncoding="UTF-8" description="One potential match: both reports, the total score and its breakdown" %>
<%@ attribute name="match" required="true" type="com.reclaim.model.Match" %>
<%@ attribute name="viewerId" required="true" type="java.lang.Integer" %>
<%@ attribute name="compact" required="false" type="java.lang.Boolean" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="ui" tagdir="/WEB-INF/tags" %>
<c:set var="iOwnLost" value="${match.lostItem.userId == viewerId}"/>
<c:set var="mine" value="${iOwnLost ? match.lostItem : match.foundItem}"/>
<c:set var="theirs" value="${iOwnLost ? match.foundItem : match.lostItem}"/>
<article class="match-card match-card--${fn:toLowerCase(match.confidence)}">
    <div class="match-card__pair">
        <ui:miniItem item="${mine}" caption="Your ${fn:toLowerCase(mine.type.label)} report"/>
        <div class="score-ring" style="--p:${match.score}" title="Match score ${match.score} out of 100${match.timeBonus > 0 ? ' (includes time bonus)' : ''}">
            <div class="score-ring__inner">
                <strong>${match.score}%</strong>
                <small>${match.confidence}</small>
            </div>
        </div>
        <ui:miniItem item="${theirs}" caption="${theirs.type.label} by ${theirs.reporterName}"/>
    </div>
    <c:if test="${not compact}">
        <div class="breakdown" aria-label="Score breakdown">
            <div class="breakdown__row">
                <span class="breakdown__label"><ui:icon name="tag" size="14"/> Category</span>
                <span class="breakdown__bar"><span style="width:${match.categoryScore * 4}%"></span></span>
                <span class="breakdown__value">${match.categoryScore}/25</span>
            </div>
            <div class="breakdown__row">
                <span class="breakdown__label"><ui:icon name="droplet" size="14"/> Colour</span>
                <span class="breakdown__bar"><span style="width:${match.colourScore * 5}%"></span></span>
                <span class="breakdown__value">${match.colourScore}/20</span>
            </div>
            <div class="breakdown__row">
                <span class="breakdown__label"><ui:icon name="map-pin" size="14"/> Location</span>
                <span class="breakdown__bar"><span style="width:${match.locationScore * 4}%"></span></span>
                <span class="breakdown__value">${match.locationScore}/25</span>
            </div>
            <div class="breakdown__row">
                <span class="breakdown__label"><ui:icon name="calendar" size="14"/> Date</span>
                <span class="breakdown__bar"><span style="width:${fn:substringBefore(match.dateScore * 100 / 15, '.')}%"></span></span>
                <span class="breakdown__value">${match.dateScore}/15</span>
            </div>
            <div class="breakdown__row">
                <span class="breakdown__label"><ui:icon name="list" size="14"/> Description</span>
                <span class="breakdown__bar"><span style="width:${fn:substringBefore(match.descriptionScore * 100 / 15, '.')}%"></span></span>
                <span class="breakdown__value">${match.descriptionScore}/15</span>
            </div>
            <div class="breakdown__row breakdown__row--bonus" title="Same date, and both reports give a time range: +6 if the ranges overlap or are at most 2 hours apart, +3 otherwise">
                <span class="breakdown__label"><ui:icon name="clock" size="14"/> Time bonus</span>
                <span class="breakdown__bar"><span style="width:${fn:substringBefore(match.timeBonus * 100 / 6, '.')}%"></span></span>
                <span class="breakdown__value">+${match.timeBonus}</span>
            </div>
            <c:if test="${match.uncappedScore > 100}">
                <p class="breakdown__note small muted">Base ${match.baseScore} + time bonus ${match.timeBonus}; the displayed score is capped at 100.</p>
            </c:if>
        </div>
    </c:if>
</article>
