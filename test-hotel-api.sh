#!/usr/bin/env bash
# Requires curl and jq. Run while the Spring Boot application is running.
set -eu
BASE_URL="${BASE_URL:-http://localhost:8080}"
API="$BASE_URL/api"
RUN_ID="$(date +%s)-$$"
CITY="TestCity-$RUN_ID"
CHECK_IN="${CHECK_IN:-2027-06-10}"
CHECK_OUT="${CHECK_OUT:-2027-06-12}"
PASS=0
FAIL=0
BODY=$(mktemp)
trap 'rm -f "$BODY"' EXIT
for cmd in curl jq; do
    command -v "$cmd" >/dev/null || { echo "Install $cmd first"; exit 1; }
done

# Every request checks both HTTP status and a JSON assertion.
check() {
    local name="$1" expected="$2" assertion="$3"
    shift 3
    local status
    if ! status=$(curl -sS --max-time 30 -o "$BODY" -w '%{http_code}' "$@"); then
        echo "FAIL: $name (connection error)"
        FAIL=$((FAIL + 1))
        return
    fi
    if [ "$status" = "$expected" ] && jq -e "$assertion" "$BODY" >/dev/null 2>&1; then
        echo "PASS: $name (HTTP $status)"
        PASS=$((PASS + 1))
    else
        echo "FAIL: $name (expected HTTP $expected, got $status; assertion: $assertion)"
        cat "$BODY"; echo
        FAIL=$((FAIL + 1))
    fi
}
post() {
    local name="$1" status="$2" assertion="$3" path="$4" data="$5"
    check "$name" "$status" "$assertion" -X POST "$API/$path" \
        -H 'Content-Type: application/json' --data "$data"
}
get_id() {
    jq -er '.id | select(type == "string" and length > 0)' "$BODY" || {
        echo 'Cannot continue: missing ID from setup response' >&2; exit 1;
    }
}
search() {
    local name="$1" assertion="$2"
    shift 2
    check "$name" 200 "$assertion" -G "$API/properties" \
        --data-urlencode "checkIn=$CHECK_IN" --data-urlencode "checkOut=$CHECK_OUT" \
        --data-urlencode 'guests=2' "$@"
}
book_data() {
    jq -nc --arg p "$PROPERTY_ID" --arg i "$1" --arg o "$2" --argjson g "$3" \
        '{propertyId:$p,roomType:"DELUXE",checkIn:$i,checkOut:$o,guests:$g}'
}
new_booking() {
    post "$1" 201 '.status == "PENDING_PAYMENT" and .amount == 5000' bookings "$BOOK_DATA"
    BOOKING_ID=$(get_id)
}
pay() {
    post "$1" "$2" "$3" "bookings/$BOOKING_ID/pay" \
        "$(jq -nc --arg m "$4" --argjson f "$5" '{method:$m,fail:$f}')"
}
cancel() {
    check "$1" 200 "$2" -X POST "$API/bookings/$BOOKING_ID/cancel"
}

check 'Application status' 200 '.status == "RUNNING"' "$API"
post 'Create owner' 201 '.name == "Royal Hotels Group"' owners '{"name":"Royal Hotels Group"}'
OWNER_ID=$(get_id)
post 'Add first property' 201 '.rooms | length == 2' properties "$(jq -nc --arg owner "$OWNER_ID" --arg city "$CITY" '{ownerId:$owner,name:"Royal Grand Hotel",city:$city,locality:"Whitefield",stars:5,amenities:["wifi","pool","parking","gym"],rooms:[{type:"DELUXE",capacity:2,count:1,price:2500},{type:"SUITE",capacity:4,count:2,price:5000}]}')"
PROPERTY_ID=$(get_id)
post 'Add second property under same owner' 201 ".ownerId == \"$OWNER_ID\"" properties "$(jq -nc --arg owner "$OWNER_ID" --arg city "$CITY" '{ownerId:$owner,name:"Royal Comfort Hotel",city:$city,locality:"Koramangala",stars:3,amenities:["wifi","parking"],rooms:[{type:"STANDARD",capacity:2,count:5,price:1500}]}')"
SECOND_ID=$(get_id)
BOTH="any(.[]; .id == \"$PROPERTY_ID\") and any(.[]; .id == \"$SECOND_ID\")"
FIRST="length == 1 and .[0].id == \"$PROPERTY_ID\""
search 'Browse all properties' "$BOTH"
search 'Filter city' "$BOTH and length == 2" --data-urlencode "city=$CITY"
search 'Filter locality' "$FIRST" --data-urlencode "city=$CITY" --data-urlencode 'locality=Whitefield'
search 'Filter price' "$BOTH and length == 2 and all(.[]; all(.rooms[]; .price >= 1000 and .price <= 3000))" --data-urlencode "city=$CITY" --data-urlencode 'minPrice=1000' --data-urlencode 'maxPrice=3000'
search 'Filter stars' "$FIRST" --data-urlencode "city=$CITY" --data-urlencode 'minStars=4'
search 'Filter amenities' "$FIRST" --data-urlencode "city=$CITY" --data-urlencode 'amenities=wifi,pool'
search 'All filters' "$FIRST" --data-urlencode "city=$CITY" --data-urlencode 'locality=Whitefield' --data-urlencode 'minPrice=1000' --data-urlencode 'maxPrice=3000' --data-urlencode 'minStars=4' --data-urlencode 'amenities=wifi,pool'
BOOK_DATA=$(book_data "$CHECK_IN" "$CHECK_OUT" 2)
new_booking 'Create booking'
check 'Get pending booking' 200 '.status == "PENDING_PAYMENT"' "$API/bookings/$BOOKING_ID"
post 'Reject double booking' 409 '.error != null' bookings "$BOOK_DATA"
search 'Unavailable property excluded' 'length == 0' --data-urlencode "city=$CITY" --data-urlencode 'locality=Whitefield' --data-urlencode 'maxPrice=3000'
pay 'Reject unsupported payment' 400 '.error != null' BITCOIN false
pay 'UPI payment' 200 '.status == "CONFIRMED" and .paymentId != null' UPI false
PAYMENT_ID=$(jq -er '.paymentId' "$BODY")
pay 'Repeated payment' 200 ".status == \"CONFIRMED\" and .paymentId == \"$PAYMENT_ID\"" UPI false
cancel 'Cancel and refund' '.status == "CANCELLED" and .refund == 5000'
check 'Get cancelled booking' 200 '.status == "CANCELLED"' "$API/bookings/$BOOKING_ID"
cancel 'Repeat cancellation' '.status == "CANCELLED" and .refund == 5000'
search 'Inventory released' "$FIRST" --data-urlencode "city=$CITY" --data-urlencode 'locality=Whitefield' --data-urlencode 'maxPrice=3000'
for method in CARD WALLET; do
    new_booking "Create booking for $method"
    pay "$method payment" 200 '.status == "CONFIRMED" and .paymentId != null' "$method" false
    cancel "Cancel $method booking" '.status == "CANCELLED" and .refund == 5000'
done
new_booking 'Create booking for failed payment'
pay 'Failed payment' 200 '.status == "PAYMENT_FAILED" and .paymentId == null' UPI true
search 'Inventory released after payment failure' "$FIRST" --data-urlencode "city=$CITY" --data-urlencode 'locality=Whitefield' --data-urlencode 'maxPrice=3000'
post 'Invalid date range' 400 '.error != null' bookings "$(book_data "$CHECK_OUT" "$CHECK_IN" 2)"
post 'Invalid guest capacity' 400 '.error != null' bookings "$(book_data "$CHECK_IN" "$CHECK_OUT" 5)"
check 'Missing booking' 404 '.error != null' "$API/bookings/INVALID-$RUN_ID"
printf '\nResults: %s passed, %s failed\n' "$PASS" "$FAIL"
[ "$FAIL" -eq 0 ]
