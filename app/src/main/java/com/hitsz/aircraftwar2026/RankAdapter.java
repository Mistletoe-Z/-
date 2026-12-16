package com.hitsz.aircraftwar2026;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import com.hitsz.aircraftwar2026.dao.Record;

import java.util.List;

/**
 * 排行榜列表适配器：管理数据，数据变化后 notifyDataSetChanged 刷新列表。
 * 行视图通过 convertView + ViewHolder 复用，降低内存占用。
 */
public class RankAdapter extends BaseAdapter {

    /** 删除按钮回调，由 Activity 实现，Adapter 本身不碰存储层 */
    public interface OnDeleteListener {
        void onDelete(Record record);
    }

    private final Context context;
    private final List<Record> data;
    private final OnDeleteListener listener;
    /** 本地榜可以删除；云端榜是别人的数据，不显示删除按钮 */
    private boolean showDelete = true;

    public void setShowDelete(boolean showDelete) {
        this.showDelete = showDelete;
    }

    public RankAdapter(Context context, List<Record> data, OnDeleteListener listener) {
        this.context = context;
        this.data = data;
        this.listener = listener;
    }

    @Override
    public int getCount() {
        return data.size();
    }

    @Override
    public Record getItem(int position) {
        return data.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_rank, parent, false);
            holder = new ViewHolder();
            holder.tvRank = convertView.findViewById(R.id.tv_rank);
            holder.tvName = convertView.findViewById(R.id.tv_name);
            holder.tvScore = convertView.findViewById(R.id.tv_score);
            holder.tvTime = convertView.findViewById(R.id.tv_time);
            holder.btnDelete = convertView.findViewById(R.id.btn_delete);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        final Record record = data.get(position);
        holder.tvRank.setText(String.valueOf(position + 1));
        holder.tvName.setText(record.getName());
        holder.tvScore.setText(String.valueOf(record.getScore()));
        holder.tvTime.setText(record.getTime());

        // 第一名高亮显示
        int color = position == 0 ? Color.parseColor("#FFC107") : Color.WHITE;
        holder.tvRank.setTextColor(color);
        holder.tvName.setTextColor(color);
        holder.tvScore.setTextColor(color);
        holder.tvTime.setTextColor(color);

        // INVISIBLE 而不是 GONE：保留位置，让各列在两种榜单里对齐
        holder.btnDelete.setVisibility(showDelete ? View.VISIBLE : View.INVISIBLE);
        holder.btnDelete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDelete(record);
            }
        });
        return convertView;
    }

    private static class ViewHolder {
        TextView tvRank;
        TextView tvName;
        TextView tvScore;
        TextView tvTime;
        Button btnDelete;
    }
}
