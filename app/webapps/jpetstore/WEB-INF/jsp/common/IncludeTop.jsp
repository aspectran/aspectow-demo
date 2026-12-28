<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="aspectran" uri="aspectran.tags" %>
<%--

       Copyright 2010-2016 the original author or authors.

       Licensed under the Apache License, Version 2.0 (the "License");
       you may not use this file except in compliance with the License.
       You may obtain a copy of the License at

          http://www.apache.org/licenses/LICENSE-2.0

       Unless required by applicable law or agreed to in writing, software
       distributed under the License is distributed on an "AS IS" BASIS,
       WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
       See the License for the specific language governing permissions and
       limitations under the License.

--%>
<!-- Main Navigation Bar -->
<nav class="navbar navbar-expand-lg navbar-dark py-md-2 py-lg-0 ps-md-3" role="navigation">
    <a class="navbar-brand mx-sm-auto ms-md-2" href="<aspectran:url value="/"/>">
        <img src="<aspectran:url value="/images/logo-topbar.gif"/>" alt="JPetStore">
    </a>
    <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#main-navbar"
            aria-controls="main-navbar" aria-expanded="false" aria-label="Toggle navigation">
        <span class="navbar-toggler-icon"></span>
    </button>
    <div class="collapse navbar-collapse ps-lg-3" id="main-navbar">
        <ul class="nav navbar-nav me-auto">
            <li class="nav-item">
                <a class="${INCLUDE_PAGE eq 'catalog/Main' ? 'nav-link active' : 'nav-link'}"
                   href="<aspectran:url value="/"/>" title="Home">
                    <i class="bi bi-house-door me-1" aria-hidden="true"></i>
                    <span>Home</span>
                </a>
            </li>
            <c:forEach var="entry" items="${staticCodes.categories}">
                <c:set var="isCategoryActive"
                       value="${(not empty category and category.categoryId eq entry.key) or (not empty product and product.categoryId eq entry.key)}"/>
                <li class="nav-item">
                    <a class="${isCategoryActive ? 'nav-link active' : 'nav-link'}"
                       href="<aspectran:url value="/categories/${entry.key}"/>"
                       title="<c:out value="${entry.value}"/>">
                        <span><c:out value="${entry.value}"/></span>
                    </a>
                </li>
            </c:forEach>
        </ul>
    </div>
</nav>

<!-- Sub Utility Bar (Theme-adaptive) -->
<div class="jpetstore-topbar bg-body-tertiary border-top border-bottom shadow-sm d-print-none px-3 px-lg-4 py-2">
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div class="d-flex align-items-center gap-3 small">
            <span class="text-body-secondary d-none d-lg-inline">
                <i class="bi bi-basket3-fill me-1" aria-hidden="true"></i>
                <span>Aspectran JPetStore</span>
            </span>
            <aspectran:profile expression="prod">
                <a class="text-warning-emphasis text-decoration-none fw-medium"
                   href="https://public.aspectran.com/monitoring/#jpetstore" target="_blank"
                   title="Real-time logs, metrics, and traffic monitoring">
                    <i class="bi bi-speedometer2 me-1" aria-hidden="true"></i><span>Monitoring</span>
                </a>
            </aspectran:profile>
            <aspectran:profile expression="!prod">
                <a class="text-warning-emphasis text-decoration-none fw-medium"
                   href="<aspectran:url value="/../monitoring/#jpetstore"/>" target="_blank"
                   title="Real-time logs, metrics, and traffic monitoring">
                    <i class="bi bi-speedometer2 me-1" aria-hidden="true"></i><span>Monitoring</span>
                </a>
            </aspectran:profile>
            <a class="text-body-secondary text-decoration-none fw-medium"
               href="<aspectran:url value="/help.html"/>" title="Help">
                <i class="bi bi-question-circle me-1" aria-hidden="true"></i><span>Help</span>
            </a>
        </div>

        <div class="d-flex flex-wrap align-items-center gap-2 ms-auto">
            <!-- Search Form -->
            <form class="d-flex m-0" role="search" action="<aspectran:url value="/catalog/searchProducts"/>">
                <div class="input-group input-group-sm flex-nowrap jpetstore-search">
                    <input type="search" class="form-control" name="keyword"
                           value="<c:out value="${param.keyword}"/>"
                           placeholder="Search..." aria-label="Search" aria-describedby="jpetstore-search-btn">
                    <button class="btn btn-outline-secondary" type="submit" id="jpetstore-search-btn" title="Search">
                        <i class="bi bi-search" aria-hidden="true"></i>
                    </button>
                </div>
            </form>

            <!-- Shopping Cart -->
            <a href="<aspectran:url value="/cart/viewCart"/>" class="btn btn-success btn-sm" title="Shopping Cart">
                <i class="bi bi-cart4" aria-hidden="true"></i>
                <span class="badge text-bg-light text-success"><aspectran:eval expression="user?.cart?.numberOfItems ?: 0"/></span>
            </a>

            <c:if test="${not user.authenticated}">
                <a class="btn btn-outline-secondary btn-sm" href="<aspectran:url value="/account/signonForm"/>">
                    <i class="bi bi-box-arrow-in-right" aria-hidden="true"></i>
                    <span>Sign In</span>
                </a>
                <a class="btn btn-primary btn-sm" href="<aspectran:url value="/account/newAccountForm"/>">
                    <i class="bi bi-person-plus" aria-hidden="true"></i>
                    <span>Sign Up</span>
                </a>
            </c:if>

            <c:if test="${user.authenticated}">
                <div class="dropdown">
                    <button class="btn btn-outline-secondary btn-sm dropdown-toggle"
                            type="button" id="dropdownMenuButton" data-bs-toggle="dropdown" aria-expanded="false"
                            title="My Account">
                        <i class="bi bi-person-circle" aria-hidden="true"></i>
                        <span><c:out value="${not empty user.account ? user.account.firstName : 'Account'}"/></span>
                    </button>
                    <ul class="dropdown-menu dropdown-menu-end shadow" aria-labelledby="dropdownMenuButton">
                        <c:if test="${not empty user.account}">
                            <li class="dropdown-header">
                                Signed in as <strong><c:out value="${user.account.username}"/></strong>
                            </li>
                            <li><hr class="dropdown-divider"/></li>
                        </c:if>
                        <li>
                            <a class="dropdown-item" href="<aspectran:url value="/order/listOrders"/>">
                                <i class="bi bi-receipt me-2" aria-hidden="true"></i>My Orders
                            </a>
                        </li>
                        <li>
                            <a class="dropdown-item" href="<aspectran:url value="/account/editAccountForm"/>">
                                <i class="bi bi-person-gear me-2" aria-hidden="true"></i>My Account
                            </a>
                        </li>
                        <li><hr class="dropdown-divider"/></li>
                        <li>
                            <a class="dropdown-item text-danger" href="<aspectran:url value="/account/signoff"/>">
                                <i class="bi bi-box-arrow-right me-2" aria-hidden="true"></i>Sign Out
                            </a>
                        </li>
                    </ul>
                </div>
            </c:if>
        </div>
    </div>
</div>

<div class="container py-4 px-3 px-lg-4">
