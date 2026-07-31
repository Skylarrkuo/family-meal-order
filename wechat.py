import random
import requests
from datetime import date


class WeChatError(RuntimeError):
    pass


def get_color():
    return "#" + "%06x" % random.randint(0, 0xFFFFFF)


def get_access_token(app_id, app_secret):
    url = (
        f"https://api.weixin.qq.com/cgi-bin/token"
        f"?grant_type=client_credential&appid={app_id}&secret={app_secret}"
    )
    try:
        response = requests.get(url, timeout=10)
        response.raise_for_status()
        resp = response.json()
    except (requests.RequestException, ValueError) as exc:
        raise WeChatError('连接微信服务失败，请稍后重试') from exc
    if 'access_token' not in resp:
        raise WeChatError(f"获取 access_token 失败：{resp.get('errmsg', '配置无效')}")
    return resp['access_token']


CUTE_TAILS = [
    "今天也要好好吃饭哦~",
    "期待你做的每一道菜 ",
    "一起吃饭是最幸福的事 ",
    "有你在，吃什么都是美味 ",
    "今天也要元气满满！",
    "吃饱了才有力气想你 ",
    "你做的饭是全世界最好吃的 ",
    "今天的胃被你承包啦 ",
    "想和你吃好多好多顿饭 ",
    "人间烟火气，最抚凡人心 ",
    "一日三餐，有你就是幸福 ",
    "好好吃饭，才能好好爱 ",
    "再忙也要按时吃饭哦 ",
    "吃饭是头等大事，爱你也是 ",
    "和你一起吃饭是最期待的事 ",
    "今天也是被美食治愈的一天 ",
]


def _send_template(access_token, template_id, to_user, date_str, meal_type, summary_text, all_items_text, tails):
    """发送单条模板消息"""
    url = f"https://api.weixin.qq.com/cgi-bin/message/template/send?access_token={access_token}"
    tail = random.choice(tails)
    data = {
        "touser": to_user,
        "template_id": template_id,
        "data": {
            "date": {"value": date_str, "color": get_color()},
            "meal_type": {"value": meal_type, "color": get_color()},
            "summary": {"value": summary_text, "color": get_color()},
            "all_items": {"value": all_items_text, "color": get_color()},
            "tail": {"value": tail, "color": get_color()},
        }
    }
    headers = {'Content-Type': 'application/json'}
    try:
        response = requests.post(url, headers=headers, json=data, timeout=10)
        response.raise_for_status()
        resp = response.json()
    except (requests.RequestException, ValueError):
        return False, '连接微信服务失败'
    if resp.get('errcode') == 0:
        return True, '发送成功'
    return False, f"发送失败: {resp.get('errmsg', resp)}"


def _format_item(name, quantity):
    return f"{name}×{quantity}" if quantity > 1 else name


def send_to_all(app_id, app_secret, template_id, users, meal_type, order_date, summary,
                combined_items, custom_tails=None):
    """把一个餐次聚合成一条消息，分别推送给每位通知人。

    summary: list of dict, items 为 {'name': str, 'quantity': int}
    combined_items: 已按菜名合并的 (name, quantity) 列表
    custom_tails: list of str, 用户自定义温馨寄语
    """
    access_token = get_access_token(app_id, app_secret)
    week_list = ["星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六"]
    today = order_date if isinstance(order_date, date) else date.fromisoformat(order_date)
    date_str = f"{today} {week_list[today.isoweekday() % 7]}"

    tails = CUTE_TAILS + (custom_tails or [])

    summary_lines = []
    for s in summary:
        items_str = '、'.join(_format_item(item['name'], item['quantity']) for item in s['items'])
        line = f"{s['member']}：{items_str}"
        if s.get('note'):
            line += f"（{s['note']}）"
        summary_lines.append(line)

    summary_text = '\n'.join(summary_lines)
    all_items_text = '、'.join(_format_item(name, quantity) for name, quantity in combined_items)

    results = []
    for user in users:
        ok, msg = _send_template(
            access_token, template_id, user, date_str, meal_type,
            summary_text, all_items_text, tails,
        )
        results.append({'user': user, 'success': ok, 'message': msg})

    return results
