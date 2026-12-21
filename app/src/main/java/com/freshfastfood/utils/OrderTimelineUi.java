package com.freshfastfood.utils;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.freshfastfood.R;
import com.freshfastfood.model.OrderTimeline;
import com.kofigyan.stateprogressbar.StateProgressBar;

import java.util.List;

public final class OrderTimelineUi {

    private OrderTimelineUi() {
    }

    public static void bind(Context context,
                            StateProgressBar bar,
                            TextView cancelledBanner,
                            LinearLayout eventsContainer,
                            OrderTimeline timeline,
                            String fallbackStatus) {
        if (context == null || bar == null) {
            return;
        }
        bar.setMaxStateNumber(StateProgressBar.StateNumber.FOUR);
        bar.setStateDescriptionData(DisplayText.timelineStepLabels(context));
        bar.checkStateCompleted(true);
        bar.setVisibility(View.VISIBLE);

        boolean cancelled = timeline != null && timeline.isCancelled();
        int step = 1;
        if (timeline != null) {
            if (cancelled) {
                step = Math.max(1, timeline.getReachedStep());
            } else if (timeline.getCurrentStep() > 0) {
                step = timeline.getCurrentStep();
            } else {
                step = Math.max(1, DisplayText.timelineStep(fallbackStatus));
            }
        } else {
            int fromStatus = DisplayText.timelineStep(fallbackStatus);
            cancelled = fromStatus == 0;
            step = cancelled ? 1 : Math.max(1, fromStatus);
        }
        bar.setCurrentStateNumber(stateNumber(step));
        if (cancelledBanner != null) {
            cancelledBanner.setVisibility(cancelled ? View.VISIBLE : View.GONE);
        }
        if (eventsContainer != null) {
            bindEvents(context, eventsContainer, timeline, fallbackStatus);
        }
    }

    public static void bindHistoryToggle(TextView toggle, View eventsContainer) {
        if (toggle == null || eventsContainer == null) {
            return;
        }
        boolean expanded = Boolean.TRUE.equals(toggle.getTag());
        eventsContainer.setVisibility(expanded ? View.VISIBLE : View.GONE);
        toggle.setText(expanded ? R.string.timeline_history_hide : R.string.timeline_history_show);
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean open = !Boolean.TRUE.equals(toggle.getTag());
                toggle.setTag(open);
                eventsContainer.setVisibility(open ? View.VISIBLE : View.GONE);
                toggle.setText(open ? R.string.timeline_history_hide : R.string.timeline_history_show);
            }
        });
    }

    public static void bindPayment(Context context,
                                   TextView title,
                                   TextView tag,
                                   OrderTimeline timeline,
                                   String fallbackPaymentStatus) {
        if (context == null) {
            return;
        }
        OrderTimeline.Payment payment = timeline == null ? null : timeline.getPayment();
        String status = fallbackPaymentStatus;
        String timing = "";
        if (payment != null) {
            if (payment.getStatusKey() != null && !payment.getStatusKey().trim().isEmpty()) {
                status = payment.getStatusKey();
            } else if (payment.getStatus() != null && !payment.getStatus().trim().isEmpty()) {
                status = payment.getStatus();
            } else if (payment.isFailed()) {
                status = "failed";
            } else if (payment.isRefunded()) {
                status = "refunded";
            }
            timing = payment.getTiming();
        }
        if (title != null) {
            String heading = context.getString(R.string.timeline_payment);
            if (timing != null && !timing.trim().isEmpty()) {
                heading = heading + " · " + DisplayText.paymentTiming(context, timing);
            }
            title.setText(heading);
            title.setVisibility(View.VISIBLE);
        }
        if (tag != null) {
            tag.setText(DisplayText.paymentStatus(context, status));
            OrderStatusTags.applyPayment(tag, status);
            tag.setVisibility(View.VISIBLE);
        }
    }

    private static void bindEvents(Context context, LinearLayout container, OrderTimeline timeline, String fallbackStatus) {
        container.removeAllViews();
        List<OrderTimeline.Event> events = timeline == null ? null : timeline.getEvents();
        if (events == null || events.isEmpty()) {
            addEventRow(context, container,
                    DisplayText.timelineEventName(context, "created"),
                    "",
                    fallbackStatus == null ? "" : "");
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(context);
        for (OrderTimeline.Event event : events) {
            View row = inflater.inflate(R.layout.item_timeline_event, container, false);
            TextView title = row.findViewById(R.id.txt_timeline_title);
            TextView subtitle = row.findViewById(R.id.txt_timeline_subtitle);
            TextView at = row.findViewById(R.id.txt_timeline_at);
            title.setText(DisplayText.timelineEventTitle(context, event.getEvent(), event.getFrom(), event.getTo(),
                    event.getPaymentFrom(), event.getPaymentTo()));
            String actor = DisplayText.timelineActor(context, event.getActorType(), event.getActorName());
            String note = event.getNote() == null ? "" : event.getNote().trim();
            if (!note.isEmpty()) {
                actor = actor + " · " + note;
            }
            subtitle.setText(actor);
            subtitle.setVisibility(actor.isEmpty() ? View.GONE : View.VISIBLE);
            at.setText(event.getAt() == null ? "" : event.getAt());
            container.addView(row);
        }
    }

    private static void addEventRow(Context context, LinearLayout container, String titleText, String subtitleText, String atText) {
        View row = LayoutInflater.from(context).inflate(R.layout.item_timeline_event, container, false);
        TextView title = row.findViewById(R.id.txt_timeline_title);
        TextView subtitle = row.findViewById(R.id.txt_timeline_subtitle);
        TextView at = row.findViewById(R.id.txt_timeline_at);
        title.setText(titleText);
        subtitle.setText(subtitleText);
        subtitle.setVisibility(subtitleText == null || subtitleText.isEmpty() ? View.GONE : View.VISIBLE);
        at.setText(atText);
        container.addView(row);
    }

    private static StateProgressBar.StateNumber stateNumber(int step) {
        if (step >= 4) {
            return StateProgressBar.StateNumber.FOUR;
        }
        if (step == 3) {
            return StateProgressBar.StateNumber.THREE;
        }
        if (step == 2) {
            return StateProgressBar.StateNumber.TWO;
        }
        return StateProgressBar.StateNumber.ONE;
    }
}
