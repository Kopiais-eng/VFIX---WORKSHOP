package com.example.workshopapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.switchmaterial.SwitchMaterial;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WorkshopAdapter extends RecyclerView.Adapter<WorkshopAdapter.WorkshopViewHolder> {

    private WorkshopModel workshopModel;
    private OnWorkshopUpdateListener listener;

    public interface OnWorkshopUpdateListener {
        void onUpdateClick(WorkshopModel updatedModel);
        void onImageEditClick();
        void onQrEditClick();
        void onStatusToggle(boolean isOpen);
    }

    public WorkshopAdapter(WorkshopModel workshopModel, OnWorkshopUpdateListener listener) {
        this.workshopModel = workshopModel;
        this.listener = listener;
    }

    public void updateImage(String uri) {
        if (workshopModel != null) {
            workshopModel.setImageUrl(uri);
            notifyItemChanged(0);
        }
    }

    @NonNull
    @Override
    public WorkshopViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_manage_workshop, parent, false);
        return new WorkshopViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull WorkshopViewHolder holder, int position) {
        if (workshopModel == null) return;

        holder.tvName.setText(workshopModel.getWorkshopName());

        // 1. Instant Status Update Logic
        holder.switchStatus.setOnCheckedChangeListener(null);
        holder.switchStatus.setChecked(workshopModel.isOpen());
        holder.switchStatus.setText(workshopModel.isOpen() ? "Open" : "Closed");
        holder.switchStatus.setOnCheckedChangeListener((buttonView, isChecked) -> {
            workshopModel.setOpen(isChecked);
            holder.switchStatus.setText(isChecked ? "Open" : "Closed");
            listener.onStatusToggle(isChecked);
        });

        // 2. Main Workshop Image
        if (workshopModel.getImageUrl() != null && !workshopModel.getImageUrl().isEmpty()) {
            Glide.with(holder.itemView.getContext()).load(workshopModel.getImageUrl()).into(holder.ivImage);
        }

        // 3. Category Types (Car, Bike, Towing)
        holder.toggleGroup.clearChecked();
        if (workshopModel.getTypes() != null) {
            if (workshopModel.getTypes().contains("Car")) holder.toggleGroup.check(R.id.btn_manage_car);
            if (workshopModel.getTypes().contains("Bike")) holder.toggleGroup.check(R.id.btn_manage_bike);
            if (workshopModel.getTypes().contains("Towing")) holder.toggleGroup.check(R.id.btn_manage_towing);
        }

        // 4. Specific Services Chips
        holder.cgServices.removeAllViews();
        if (workshopModel.getSpecificServices() != null) {
            for (String service : workshopModel.getSpecificServices()) {
                addChipToGroup(holder.cgServices, service);
            }
        }

        // 5. QR Code Logic
        if (workshopModel.getQrImageUrl() != null && !workshopModel.getQrImageUrl().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(workshopModel.getQrImageUrl())
                    .into(holder.ivPaymentQR);
        } else {
            holder.ivPaymentQR.setImageResource(R.drawable.avatar);
        }

        // --- Listeners ---

        holder.btnUploadQR.setOnClickListener(v -> listener.onQrEditClick());

        holder.btnAddService.setOnClickListener(v -> {
            String serviceName = holder.etNewService.getText().toString().trim();
            if (!serviceName.isEmpty()) {
                if (workshopModel.getSpecificServices() == null) {
                    workshopModel.setSpecificServices(new ArrayList<>());
                }
                if (!workshopModel.getSpecificServices().contains(serviceName)) {
                    workshopModel.getSpecificServices().add(serviceName);
                    addChipToGroup(holder.cgServices, serviceName);
                    holder.etNewService.setText("");
                }
            }
        });

        holder.fabEditImage.setOnClickListener(v -> listener.onImageEditClick());

        holder.btnUpdate.setOnClickListener(v -> {
            List<Integer> checkedIds = holder.toggleGroup.getCheckedButtonIds();
            ArrayList<String> types = new ArrayList<>();
            if (checkedIds.contains(R.id.btn_manage_car)) types.add("Car");
            if (checkedIds.contains(R.id.btn_manage_bike)) types.add("Bike");
            if (checkedIds.contains(R.id.btn_manage_towing)) types.add("Towing");

            workshopModel.setTypes(types);
            listener.onUpdateClick(workshopModel);
        });
    }

    private void addChipToGroup(ChipGroup chipGroup, String serviceName) {
        Chip chip = new Chip(chipGroup.getContext());
        chip.setText(serviceName);
        chip.setCloseIconVisible(true);
        chip.setClickable(false);
        chip.setOnCloseIconClickListener(v -> {
            if (workshopModel.getSpecificServices() != null) {
                workshopModel.getSpecificServices().remove(serviceName);
            }
            chipGroup.removeView(chip);
        });
        chipGroup.addView(chip);
    }

    @Override
    public int getItemCount() {
        return workshopModel != null ? 1 : 0;
    }

    public static class WorkshopViewHolder extends RecyclerView.ViewHolder {
        ShapeableImageView ivImage, ivPaymentQR; // Fixed: Added ivPaymentQR here
        View fabEditImage;
        TextView tvName;
        SwitchMaterial switchStatus;
        MaterialButtonToggleGroup toggleGroup;
        MaterialButton btnUpdate, btnAddService, btnUploadQR; // Fixed: Removed duplicates
        EditText etNewService;
        ChipGroup cgServices;

        public WorkshopViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.ivManageWorkshopImage);
            fabEditImage = itemView.findViewById(R.id.fabEditImage);
            ivPaymentQR = itemView.findViewById(R.id.ivPaymentQR);
            btnUploadQR = itemView.findViewById(R.id.btnUploadQR);
            tvName = itemView.findViewById(R.id.tvWorkshopName);
            switchStatus = itemView.findViewById(R.id.switchStatus);
            toggleGroup = itemView.findViewById(R.id.manage_type_toggle_group);
            btnUpdate = itemView.findViewById(R.id.btnUpdateWorkshop);
            btnAddService = itemView.findViewById(R.id.btnAddService);
            etNewService = itemView.findViewById(R.id.etNewService);
            cgServices = itemView.findViewById(R.id.cgServices);
        }
    }
}