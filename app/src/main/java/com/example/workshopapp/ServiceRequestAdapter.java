package com.example.workshopapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ServiceRequestAdapter extends RecyclerView.Adapter<ServiceRequestAdapter.RequestViewHolder> {

    private List<ServiceRequest> requestList;
    private OnRequestActionListener listener;

    public interface OnRequestActionListener {
        void onAccept(ServiceRequest request);
        void onDecline(ServiceRequest request);
        void onArrived(ServiceRequest request);
        void onComplete(ServiceRequest request);
        void onViewReceipt(ServiceRequest request);
        void onViewSummary(ServiceRequest request);// Interface is correct!
    }

    public ServiceRequestAdapter(List<ServiceRequest> requestList, OnRequestActionListener listener) {
        this.requestList = requestList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public RequestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_service_request, parent, false);
        return new RequestViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RequestViewHolder holder, int position) {
        ServiceRequest request = requestList.get(position);

        holder.tvName.setText(request.getTravellerName());
        holder.tvTopic.setText("Topic: " + request.getTopic());
        holder.tvDesc.setText(request.getDescription());
        holder.tvVehicleBrand.setText("Brand: " + (request.getVehicleBrand() != null ? request.getVehicleBrand() : "--"));
        holder.tvPlateNo.setText("Plate: " + (request.getPlateNo() != null ? request.getPlateNo() : "--"));

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
        holder.tvTime.setText(sdf.format(new Date(request.getTimestamp())));
        String status = request.getStatus();

        // RESET VISIBILITY FOR RECYCLING
        holder.layoutActions.setVisibility(View.VISIBLE);
        holder.tvStatus.setVisibility(View.GONE);
        holder.btnAccept.setVisibility(View.VISIBLE);
        holder.btnDecline.setVisibility(View.VISIBLE);
        holder.btnViewReceipt.setVisibility(View.GONE);

        // --- UPDATED STATUS LOGIC ---
        if ("pending".equals(status)) {
            holder.btnAccept.setText("Accept");
            holder.btnDecline.setText("Decline");
            holder.btnAccept.setOnClickListener(v -> listener.onAccept(request));
            holder.btnDecline.setOnClickListener(v -> listener.onDecline(request));

        } else if ("accepted".equals(status)) {
            holder.btnAccept.setText("Navigate");
            holder.btnDecline.setText("I have Arrived");
            holder.btnAccept.setOnClickListener(v -> listener.onAccept(request));
            holder.btnDecline.setOnClickListener(v -> listener.onArrived(request));

        } else if ("arrived".equals(status)) {
            holder.btnDecline.setVisibility(View.GONE);
            holder.btnAccept.setText("Complete Job");
            holder.btnAccept.setOnClickListener(v -> listener.onComplete(request));

        } else if ("completed".equals(status)) {
            // NEW STATE: Bill is filled, but not paid yet
            holder.layoutActions.setVisibility(View.VISIBLE);
            holder.btnDecline.setVisibility(View.GONE);
            holder.btnAccept.setVisibility(View.GONE);

            holder.btnViewSummary.setVisibility(View.VISIBLE);
            holder.btnViewSummary.setOnClickListener(v -> listener.onViewSummary(request));

        } else if ("paid".equals(status)) {
            // HISTORY STATE WITH RECEIPT
            holder.layoutActions.setVisibility(View.GONE);
            holder.tvStatus.setVisibility(View.VISIBLE);
            holder.tvStatus.setText("Status: " + status.toUpperCase());

            // SHOW THE RECEIPT BUTTON
            holder.btnViewReceipt.setVisibility(View.VISIBLE);
            holder.btnViewReceipt.setOnClickListener(v -> listener.onViewReceipt(request));

        } else {
            // GENERAL HISTORY (Declined/Cancelled)
            holder.layoutActions.setVisibility(View.GONE);
            holder.tvStatus.setVisibility(View.VISIBLE);
            holder.tvStatus.setText("Status: " + (status != null ? status.toUpperCase() : "UNKNOWN"));
        }
    }

    @Override
    public int getItemCount() {
        return requestList.size();
    }

    public static class RequestViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvTime, tvTopic, tvDesc, tvStatus, tvVehicleBrand, tvPlateNo;
        View layoutActions;
        MaterialButton btnAccept, btnDecline, btnViewReceipt, btnViewSummary;

        public RequestViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvTravellerName);
            tvTime = itemView.findViewById(R.id.tvTimestamp);
            tvTopic = itemView.findViewById(R.id.tvServiceTopic);
            tvDesc = itemView.findViewById(R.id.tvDescription);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvVehicleBrand = itemView.findViewById(R.id.tvVehicleBrand);
            tvPlateNo = itemView.findViewById(R.id.tvPlateNo);
            layoutActions = itemView.findViewById(R.id.layoutActions);
            btnAccept = itemView.findViewById(R.id.btnAccept);
            btnDecline = itemView.findViewById(R.id.btnDecline);
            btnViewReceipt = itemView.findViewById(R.id.btnViewReceipt);
            btnViewSummary = itemView.findViewById(R.id.btnViewSummary);
        }
    }
}