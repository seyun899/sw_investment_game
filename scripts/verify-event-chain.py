"""Exercise the real Compose API through the frontend proxy, using disposable games."""
import json
import os
import urllib.error
import urllib.request


API = os.environ["GAME_API_URL"].rstrip("/")


def request(path, body=None, method="GET", expected=200):
    data = None if body is None else json.dumps(body).encode("utf-8")
    req = urllib.request.Request(API + path, data=data, method=method,
                                 headers={"Accept": "application/json", "Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=15) as response:
            code, payload = response.status, json.load(response)
    except urllib.error.HTTPError as error:
        code, payload = error.code, json.load(error)
    assert code == expected, (method, path, code, payload)
    return payload


def verify_game(index):
    state = request("/games", method="POST", expected=201)
    path = "/games/" + state["gameId"]
    assert state["currentMonth"] == 1 and state["cash"] == 10_000_000
    first_asset = next(asset for asset in state["assets"] if asset["symbol"] == "CSME")
    assert first_asset["name"] == "\ucf54\uc2a4\ubaa8 \uc5d0\ub108\uc9c0", first_asset
    assert first_asset["category"] == "\uc5d0\ub108\uc9c0", first_asset
    assert not state["pendingAugments"] and state["canTrade"]
    assert not state["eventHistory"] and not state["activeAugments"]
    assert all(news["discoveredMonth"] is None for news in state["eventChain"]["news"])
    assert all(chain["occurrence"] is None for chain in state["eventChain"]["chains"])
    state = request(path + "/trades", {"assetId": state["assets"][0]["id"], "side": "buy", "quantity": 1}, "POST")
    asset = state["assets"][0]
    starting_cash = state["cash"]
    state = request(path + "/danta/start", {"assetId": asset["id"], "budget": asset["price"] * 2, "quantity": 1}, "POST")
    assert state["dantaSession"] and not state["canTrade"]
    request(path + "/months/next", {"currentMonth": 1}, "POST", 409)
    state = request(path + "/danta/trades", {"side": "buy", "price": asset["price"]}, "POST")
    assert state["dantaSession"]["shares"] == 1
    state = request(path + "/danta/finish", {"price": asset["price"]}, "POST")
    assert state["dantaSession"] is None and state["cash"] == starting_cash
    discovered, occurred, forced = {}, set(), 0
    while state["status"] == "PLAYING":
        month = state["currentMonth"]
        if state["pendingAugments"]:
            assert len(state["pendingAugments"]) == 3
            assert len({item["id"] for item in state["pendingAugments"]}) == 3
            assert all(item["effectType"] == "NORMAL_EVENT" and item["id"] == item["normalEvent"]["id"]
                       for item in state["pendingAugments"])
            request(path + "/trades", {"assetId": state["assets"][0]["id"], "side": "buy", "quantity": 1}, "POST", 409)
            choice = next(item for item in state["pendingAugments"] if item["effectType"] != "CASH_BONUS")
            body = {"currentMonth": month, "selectedAugmentId": choice["id"]}
            selected = request(path + "/augments/select", body, "POST")
            assert selected["currentMonth"] == month and selected["canTrade"]
            assert selected["eventChain"] == state["eventChain"] and selected["histories"] == state["histories"]
            assert selected["eventHistory"][:-1] == state["eventHistory"]
            assert selected["eventHistory"][-1]["eventId"] == choice["id"]
            assert selected["eventHistory"][-1]["month"] == month
            assert selected["marketEvent"]["eventId"] == choice["id"]
            if choice["durationMonths"]:
                assert selected["activeAugments"][-1]["normalEvent"] == choice["normalEvent"]
            request(path + "/augments/select", body, "POST", 400)
            assert request(path) == selected
            state = selected
        selected_history = state["eventHistory"]
        active_before = state["activeAugments"]
        state = request(path + "/months/next", {"currentMonth": month}, "POST")
        assert state["eventHistory"] == selected_history, "A separate automatic market event was recorded"
        elapsed = state["currentMonth"] - month
        assert [(a["id"], a["remainingMonths"]) for a in state["activeAugments"]] == [
            (a["id"], a["remainingMonths"] - elapsed) for a in active_before if a["remainingMonths"] > elapsed]
        transition = state["eventChain"]["lastTransition"]
        skip = transition["extraMonthsSkipped"]
        assert skip in (0, 1) and transition["fromMonth"] == month
        assert state["currentMonth"] == transition["toMonth"] == month + 1 + skip
        forced += skip
        request(path + "/months/next", {"currentMonth": month}, "POST", 409)
        assert request(path) == state
        report = state["pendingSettlement"]
        assert (report["fromMonth"], report["toMonth"]) == (month, state["currentMonth"])
        assert not state["canTrade"]
        if month == 1:
            assert len(report["dantaResults"]) == 1 and report["dantaProfit"] == 0
        state = request(path + "/settlements/" + report["id"] + "/ack", method="POST")
        assert state["pendingSettlement"] is None
        news = state["eventChain"]["news"]
        current_news = {item["id"]: item["discoveredMonth"] for item in news if item["discoveredMonth"] is not None}
        assert all(current_news[item] == first_month for item, first_month in discovered.items())
        added = current_news.keys() - discovered.keys()
        assert 0 <= len(added) <= 2
        if len(discovered) < len(news):
            assert len(added) >= 1
        assert all(current_news[item] == month for item in added)
        for item in news:
            assert "grade" not in item and "effects" not in item and "weight" not in item
            if item["discoveredMonth"] is None:
                assert item["title"] is None and item["description"] is None
        current_events = set()
        for chain in state["eventChain"]["chains"]:
            assert chain["discoveredCount"] == sum(item in current_news for item in chain["requiredNewsIds"])
            occurrence = chain["occurrence"]
            if occurrence:
                current_events.add(chain["id"])
                assert set(occurrence["newsIds"]) == set(chain["requiredNewsIds"])
                assert set(occurrence["newsIds"]) <= current_news.keys()
                assert chain["title"] and chain["description"]
                if chain["id"] not in occurred:
                    assert occurrence["month"] == month
            else:
                assert chain["title"] is None and chain["description"] is None
        assert occurred <= current_events
        discovered, occurred = current_news, current_events
        expected_months = list(range(1, state["currentMonth"] + 1))
        assert all([point["month"] for point in history] == expected_months for history in state["histories"].values())
        assert [point["month"] for point in state["performanceHistory"]] == expected_months
        assert state["canTrade"] == (state["status"] == "PLAYING" and not state["pendingAugments"])
    assert state["currentMonth"] == 12 and not state["pendingAugments"]
    assert state["performanceHistory"][-1]["totalAssets"] == state["portfolio"]["totalAssets"]
    if os.environ.get("SKIP_RESULT_SUBMISSION") != "1":
        result = request(path + "/result", {"nickname": "chain-ci-" + str(index)}, "POST", 201)
        assert result["totalAssets"] == state["portfolio"]["totalAssets"]
        assert result["returnRate"] == state["portfolio"]["returnRate"]
        request(path + "/result", {"nickname": "duplicate"}, "POST", 409)
    print(json.dumps({"game": index, "news": len(discovered), "specialEvents": len(occurred), "forcedMonths": forced}))


for game_index in range(2):
    verify_game(game_index)
