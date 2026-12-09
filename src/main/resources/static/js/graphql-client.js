function callGraphQL(query, variables) {
    return $.ajax({
        url: "/graphql",
        type: "POST",
        contentType: "application/json",
        dataType: "json",
        data: JSON.stringify({
            query: query,
            variables: variables || {}
        })
    }).then(function (res) {
        if (res.errors && res.errors.length > 0) {
            return $.Deferred().reject(res.errors[0].message || "Lỗi GraphQL").promise();
        }
        return res.data;
    }, function (xhr) {
        return $.Deferred().reject("Lỗi kết nối server (" + xhr.status + ")").promise();
    });
}

function uploadFileIfSelected(fileInputSelector) {
    const input = $(fileInputSelector)[0];
    if (!input || !input.files || input.files.length === 0) {
        return $.Deferred().resolve(null).promise();
    }
    const formData = new FormData();
    formData.append("file", input.files[0]);
    return $.ajax({
        url: "/api/upload",
        type: "POST",
        data: formData,
        dataType: "json",
        cache: false,
        contentType: false,
        processData: false
    }).then(function (res) {
        return res.filename;
    }, function () {
        return $.Deferred().reject("Upload file thất bại").promise();
    });
}

function showMessage(text, isSuccess) {
    $("#statusAlert")
        .text(text)
        .attr("class", "alert py-2 px-3 small " + (isSuccess ? "alert-success" : "alert-danger"));
}

function buildThumbCell(filename, altText) {
    const $td = $("<td>").addClass("text-center");
    if (filename) {
        $("<img>")
            .addClass("thumb")
            .attr("src", "/uploads/" + encodeURIComponent(filename))
            .attr("alt", altText || "image")
            .appendTo($td);
    } else {
        $td.text("-");
    }
    return $td;
}

function formatPrice(value) {
    return Number(value || 0).toLocaleString("vi-VN") + " đ";
}

function renderPagination($container, pageData, onPageClick) {
    $container.empty();
    const totalPages = pageData.totalPages || 0;
    const current = pageData.number || 0;
    if (totalPages <= 1) {
        return;
    }

    const $ul = $("<ul>").addClass("pagination pagination-sm mb-0");

    const addItem = function (label, targetPage, disabled, active) {
        const $li = $("<li>").addClass("page-item");
        if (disabled) {
            $li.addClass("disabled");
        }
        if (active) {
            $li.addClass("active");
        }
        const $btn = $("<button>").attr("type", "button").addClass("page-link").text(label);
        if (!disabled && !active) {
            $btn.on("click", function () {
                onPageClick(targetPage);
            });
        }
        $li.append($btn).appendTo($ul);
    };

    addItem("Trước", current - 1, current <= 0, false);
    for (let i = 0; i < totalPages; i++) {
        addItem(String(i + 1), i, false, i === current);
    }
    addItem("Sau", current + 1, current >= totalPages - 1, false);
    $container.append($ul);
}
