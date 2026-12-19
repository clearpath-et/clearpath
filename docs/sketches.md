# Page sketches

Mobile first, 360px wide. Desktop keeps the same order and adds a second column only where noted. Skeletons stand in for waiting content. No photos.

Status chips use the words Approved, Pending, and Rejected.

## Landing

```text
360px
┌──────────────────────────┐
│ ClearPath          Log in│
│                          │
│ Clear your offices       │
│ in one request.          │
│                          │
│ [ Start a request ]      │
│ [ Verify a certificate ] │
│                          │
│ Library · Dorm · Cafe    │
│ Department · Registrar   │
└──────────────────────────┘
```

Desktop: the two actions sit side by side. The office names stay in one row.

## Login

```text
360px
┌──────────────────────────┐
│ ClearPath                │
│ Log in                   │
│ University ID            │
│ [                    ]   │
│ Password                 │
│ [                    ]   │
│ [ Log in             ]   │
│ New student? Register    │
└──────────────────────────┘
```

Desktop: the form stays a narrow card in the center.

## Register

```text
360px
┌──────────────────────────┐
│ Create account           │
│ University ID            │
│ Full name                │
│ Email                    │
│ Phone                    │
│ Department        [ v ]  │
│ Password                 │
│ [ Register           ]   │
└──────────────────────────┘
```

Desktop: two fields per row, still one submit button.

## Student home

```text
360px
┌──────────────────────────┐
│ Hi, Selam          Bell  │
│ Current request          │
│ Graduation · 2026        │
│ Pending                  │
│ [ Open tracker ]         │
│ [ New request ]          │
│ Earlier requests         │
│ ▢ skeleton row           │
└──────────────────────────┘
```

Desktop: current request on the left, history on the right.

## New request

```text
360px
┌──────────────────────────┐
│ New request              │
│ Type                     │
│ ( ) Semester end         │
│ ( ) Graduation           │
│ ( ) Withdrawal           │
│ Academic year            │
│ [ 2026               ]   │
│ [ Submit request     ]   │
└──────────────────────────┘
```

Desktop: the form stays one column, max 480px.

## Request tracker

```text
360px
┌──────────────────────────┐
│ Graduation · 2026        │
│ In progress              │
│ Library        Approved  │
│ Dormitory      Pending   │
│ Cafeteria      Rejected  │
│ Reason: unpaid balance   │
│ [ Ask for re-check ]     │
│ Department     Pending   │
│ Registrar      Waiting   │
└──────────────────────────┘
```

Desktop: steps stay a vertical list. The reason sits under the rejected step.

## Office queue

```text
360px
┌──────────────────────────┐
│ Library queue            │
│ Pending (3)              │
│ Selam · UGR/1001/16      │
│ Graduation · 2026        │
│ [ Approve ] [ Reject ]   │
│ ▢ skeleton row           │
└──────────────────────────┘
```

Desktop: queue on the left, the selected student on the right. Reject asks for a reason before it saves.

## Registrar queue

```text
360px
┌──────────────────────────┐
│ Ready for registrar      │
│ Selam · UGR/1001/16      │
│ All four offices approved│
│ [ Give final approval ]  │
└──────────────────────────┘
```

Desktop: the ready list on the left, the selected request on the right.

## Admin users

```text
360px
┌──────────────────────────┐
│ Users            [ Add ] │
│ Search [             ]   │
│ Selam · Student · Active │
│ Yonas · Library · Active │
│ [ Disable ]              │
└──────────────────────────┘
```

Desktop: a table with role, office, and active state.

## Admin reports

```text
360px
┌──────────────────────────┐
│ Reports                  │
│ ▢ skeleton card          │
│ ▢ skeleton card          │
│ Where requests get stuck │
│ Library            4     │
│ Dormitory          2     │
└──────────────────────────┘
```

Desktop: count cards in a row, then the stuck-office list.

## Public verify

```text
360px
┌──────────────────────────┐
│ Verify a certificate     │
│ Code                     │
│ [ CP-2026-      ]        │
│ [ Check              ]   │
│                          │
│ Valid                    │
│ Selam Tesfaye            │
│ Issued 12 Dec 2026       │
└──────────────────────────┘
```

Desktop: the form and the result stay in one centered card. An unknown code says only that it is invalid.

## Notifications

```text
360px
┌──────────────────────────┐
│ Notifications            │
│ ● Library rejected       │
│   unpaid balance         │
│ ○ Request completed      │
│ [ Mark all read ]        │
└──────────────────────────┘
```

Desktop: the same list, wider. Unread rows use the pending color and the word Unread.
