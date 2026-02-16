import React from 'react';
import { PieChart, Pie, Cell, ResponsiveContainer } from 'recharts';

interface DonutProgressProps {
  percentage: number;
  color: string;
  size?: number;
  animationDuration?: number;
}

const DonutProgress: React.FC<DonutProgressProps> = ({ 
  percentage, 
  color, 
  size = 100, 
  animationDuration = 1500 
}) => {
  // Ensure we don't pass negative values to PieChart
  const safePercentage = Math.max(0, Math.min(100, percentage));
  
  const data = [
    { name: 'Completed', value: safePercentage },
    { name: 'Remaining', value: 100 - safePercentage },
  ];

  // Dark theme empty color: darker slate/white with low opacity
  const emptyColor = 'rgba(255, 255, 255, 0.08)'; 

  return (
    <div style={{ width: size, height: size }} className="relative flex items-center justify-center">
      <ResponsiveContainer width="100%" height="100%">
        <PieChart>
          <Pie
            data={data}
            cx="50%"
            cy="50%"
            innerRadius={size / 2 - 8}
            outerRadius={size / 2}
            startAngle={90}
            endAngle={-270}
            dataKey="value"
            stroke="none"
            isAnimationActive={true}
            animationDuration={animationDuration}
            animationBegin={0}
            animationEasing="ease-out"
          >
            <Cell key="cell-completed" fill={color} />
            <Cell key="cell-remaining" fill={emptyColor} />
          </Pie>
        </PieChart>
      </ResponsiveContainer>
    </div>
  );
};

export default DonutProgress;